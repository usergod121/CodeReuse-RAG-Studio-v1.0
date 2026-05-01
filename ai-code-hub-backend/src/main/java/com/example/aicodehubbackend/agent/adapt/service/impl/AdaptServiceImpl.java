package com.example.aicodehubbackend.agent.adapt.service.impl;

import com.example.aicodehubbackend.agent.adapt.mapper.AdaptMapper;
import com.example.aicodehubbackend.agent.adapt.model.dto.AdaptStreamRequest;
import com.example.aicodehubbackend.agent.adapt.model.vo.AdaptTaskVO;
import com.example.aicodehubbackend.agent.adapt.service.AdaptService;
import com.example.aicodehubbackend.asset.mapper.AssetMapper;
import com.example.aicodehubbackend.asset.model.vo.AssetDetailVO;
import com.example.aicodehubbackend.common.exception.BusinessException;
import com.example.aicodehubbackend.common.result.ResultCode;
import com.example.aicodehubbackend.common.util.UserContext;
import dev.langchain4j.model.openai.OpenAiChatModel;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class AdaptServiceImpl implements AdaptService {

    private static final int MAX_PROMPT_CODE_LENGTH = 16000;
    private static final int SSE_CHUNK_SIZE = 24;

    private final AdaptMapper adaptMapper;
    private final AssetMapper assetMapper;
    private final OpenAiChatModel assetChatModel;

    public AdaptServiceImpl(AdaptMapper adaptMapper,
                            AssetMapper assetMapper,
                            ObjectProvider<OpenAiChatModel> assetChatModelProvider) {
        this.adaptMapper = adaptMapper;
        this.assetMapper = assetMapper;
        this.assetChatModel = assetChatModelProvider.getIfAvailable();
    }

    @Override
    public SseEmitter streamAdapt(AdaptStreamRequest request) {
        Long userId = currentUserId();
        validateRequest(request);
        AssetDetailVO asset = assetMapper.selectAssetDetailByAssetIdAndUserId(request.getAssetId(), userId);
        if (asset == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "asset not found");
        }

        String taskId = generateTaskId();
        String projectContext = request.getProjectContext().trim();
        String inputCode = asset.getCodeContent() == null ? "" : asset.getCodeContent();
        adaptMapper.insertTask(taskId, asset.getAssetId(), userId, projectContext, inputCode, "PENDING");

        SseEmitter emitter = new SseEmitter(0L);
        runAdaptAsync(emitter, taskId, asset, projectContext, inputCode);
        return emitter;
    }

    @Override
    public AdaptTaskVO getTask(String taskId) {
        if (!StringUtils.hasText(taskId)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "taskId is required");
        }
        AdaptTaskVO task = adaptMapper.selectTaskByTaskIdAndUserId(taskId, currentUserId());
        if (task == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "adapt task not found");
        }
        return task;
    }

    @Async("assetIngestExecutor")
    public void runAdaptAsync(SseEmitter emitter, String taskId, AssetDetailVO asset, String projectContext, String inputCode) {
        try {
            send(emitter, "meta", meta(taskId, asset));
            adaptMapper.updateTaskStatus(taskId, "STREAMING");
            String output = generateAdaptedCode(asset, projectContext, inputCode);
            sendTextChunks(emitter, output);
            adaptMapper.updateTaskSuccess(taskId, output);
            send(emitter, "done", done(taskId));
            emitter.complete();
        } catch (Exception exception) {
            String message = truncateError(exception.getMessage());
            adaptMapper.updateTaskFailed(taskId, message);
            try {
                send(emitter, "error", error(message));
            } catch (IOException ignored) {
            }
            emitter.completeWithError(exception);
        }
    }

    private String generateAdaptedCode(AssetDetailVO asset, String projectContext, String inputCode) {
        if (assetChatModel == null) {
            return fallbackOutput(asset, projectContext, inputCode);
        }
        try {
            return assetChatModel.generate(buildPrompt(asset, projectContext, inputCode));
        } catch (Exception exception) {
            return fallbackOutput(asset, projectContext, inputCode)
                    + "\n\n模型调用失败：" + truncateError(exception.getMessage());
        }
    }

    private String buildPrompt(AssetDetailVO asset, String projectContext, String inputCode) {
        String code = truncateCode(inputCode);
        return "你是企业代码资产复用平台的资深代码适配 Agent。请根据目标项目上下文改写参考代码。\n"
                + "要求：\n"
                + "1. 优先输出可直接落地的完整代码。\n"
                + "2. 保留原代码核心业务意图，不要编造未提供的业务字段。\n"
                + "3. 如果上下文不足，请在输出末尾列出需要人工确认的点。\n"
                + "4. 输出结构固定为：适配后代码、关键改动说明、待确认事项。\n\n"
                + "资产名：" + asset.getAssetName() + "\n"
                + "语言：" + asset.getLanguage() + "\n"
                + "框架：" + valueOrEmpty(asset.getFramework()) + "\n"
                + "原始路径：" + valueOrEmpty(asset.getFilePath()) + "\n\n"
                + "目标项目上下文：\n" + projectContext + "\n\n"
                + "参考完整源码" + (inputCode.length() > MAX_PROMPT_CODE_LENGTH ? "（已截断）" : "") + "：\n```\n" + code + "\n```";
    }

    private String fallbackOutput(AssetDetailVO asset, String projectContext, String inputCode) {
        return "## 适配后代码\n\n```" + languageFence(asset.getLanguage()) + "\n"
                + inputCode
                + "\n```\n\n## 关键改动说明\n\n"
                + "当前未完成真实 AI 改写，已返回完整参考源码作为适配基线。\n\n"
                + "## 待确认事项\n\n"
                + "- 请根据目标项目上下文手动调整依赖、包名、分层结构和异常处理。\n"
                + "- 目标项目上下文：" + projectContext;
    }

    private void sendTextChunks(SseEmitter emitter, String text) throws IOException {
        for (int i = 0; i < text.length(); i += SSE_CHUNK_SIZE) {
            send(emitter, "delta", textPayload(text.substring(i, Math.min(i + SSE_CHUNK_SIZE, text.length()))));
        }
    }

    private void send(SseEmitter emitter, String event, Map<String, Object> data) throws IOException {
        emitter.send(SseEmitter.event().name(event).data(data));
    }

    private Map<String, Object> meta(String taskId, AssetDetailVO asset) {
        Map<String, Object> data = new HashMap<>();
        data.put("taskId", taskId);
        data.put("assetId", asset.getAssetId());
        data.put("assetName", asset.getAssetName());
        return data;
    }

    private Map<String, Object> textPayload(String text) {
        Map<String, Object> data = new HashMap<>();
        data.put("text", text);
        return data;
    }

    private Map<String, Object> done(String taskId) {
        Map<String, Object> data = new HashMap<>();
        data.put("taskId", taskId);
        data.put("status", "SUCCESS");
        return data;
    }

    private Map<String, Object> error(String message) {
        Map<String, Object> data = new HashMap<>();
        data.put("message", message);
        return data;
    }

    private void validateRequest(AdaptStreamRequest request) {
        if (request == null || request.getAssetId() == null || !StringUtils.hasText(request.getProjectContext())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "assetId and projectContext are required");
        }
    }

    private Long currentUserId() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        return userId;
    }

    private String generateTaskId() {
        return "ADAPT-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private String truncateCode(String code) {
        if (code == null) {
            return "";
        }
        return code.length() <= MAX_PROMPT_CODE_LENGTH ? code : code.substring(0, MAX_PROMPT_CODE_LENGTH);
    }

    private String truncateError(String message) {
        if (message == null) {
            return "unknown adapt error";
        }
        return message.length() <= 480 ? message : message.substring(0, 480);
    }

    private String valueOrEmpty(String value) {
        return StringUtils.hasText(value) ? value : "未填写";
    }

    private String languageFence(String language) {
        return StringUtils.hasText(language) ? language.toLowerCase() : "";
    }
}
