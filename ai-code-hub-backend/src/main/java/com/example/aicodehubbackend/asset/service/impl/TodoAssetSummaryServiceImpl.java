package com.example.aicodehubbackend.asset.service.impl;

import com.example.aicodehubbackend.asset.model.entity.CodeAsset;
import com.example.aicodehubbackend.asset.model.support.AssetSummaryResult;
import com.example.aicodehubbackend.asset.model.support.ParsedCodeAsset;
import com.example.aicodehubbackend.asset.model.support.ParsedCodeChunk;
import com.example.aicodehubbackend.asset.model.vo.CodeStructureNodeVO;
import com.example.aicodehubbackend.asset.service.AssetSummaryService;
import dev.langchain4j.model.openai.OpenAiChatModel;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class TodoAssetSummaryServiceImpl implements AssetSummaryService {

    private final OpenAiChatModel assetChatModel;

    public TodoAssetSummaryServiceImpl(ObjectProvider<OpenAiChatModel> assetChatModelProvider) {
        this.assetChatModel = assetChatModelProvider.getIfAvailable();
    }

    @Override
    public AssetSummaryResult summarize(CodeAsset asset, ParsedCodeAsset parsedCodeAsset) {
        if (assetChatModel != null) {
            try {
                AssetSummaryResult modelResult = parseModelResponse(assetChatModel.generate(buildPrompt(asset, parsedCodeAsset)));
                if (StringUtils.hasText(modelResult.getSummary())) {
                    return modelResult;
                }
            } catch (Exception ignored) {
            }
        }
        return fallbackSummary(asset, parsedCodeAsset);
    }

    private String buildPrompt(CodeAsset asset, ParsedCodeAsset parsedCodeAsset) {
        String structures = CollectionUtils.isEmpty(parsedCodeAsset.getStructures())
                ? "无结构树"
                : parsedCodeAsset.getStructures().stream()
                .map(this::formatStructure)
                .collect(Collectors.joining("\n"));
        String chunks = CollectionUtils.isEmpty(parsedCodeAsset.getChunks())
                ? "无代码片段"
                : parsedCodeAsset.getChunks().stream()
                .limit(8)
                .map(this::formatChunk)
                .collect(Collectors.joining("\n\n"));

        return "你是企业代码资产库的代码分析助手。请阅读代码资产信息，输出给研发人员看的中文说明。\n"
                + "必须按以下三段输出，每段单独一行：\n"
                + "SUMMARY: 一句话到两句话说明核心逻辑、适用场景和复用价值。\n"
                + "TAGS: 3 到 6 个中文或技术标签，用英文逗号分隔。\n"
                + "CAUTIONS: 2 到 4 条复用注意事项，用英文分号分隔。\n\n"
                + "资产名：" + asset.getAssetName() + "\n"
                + "语言：" + asset.getLanguage() + "\n"
                + "框架：" + valueOrEmpty(asset.getFramework()) + "\n"
                + "路径：" + valueOrEmpty(asset.getFilePath()) + "\n"
                + "结构树：\n" + structures + "\n\n"
                + "代码片段：\n" + chunks;
    }

    private AssetSummaryResult parseModelResponse(String response) {
        AssetSummaryResult result = new AssetSummaryResult();
        if (!StringUtils.hasText(response)) {
            return result;
        }
        for (String line : response.split("\\r?\\n")) {
            String trimmed = line.trim();
            if (trimmed.startsWith("SUMMARY:")) {
                result.setSummary(trimmed.substring("SUMMARY:".length()).trim());
            } else if (trimmed.startsWith("TAGS:")) {
                result.setTags(splitValues(trimmed.substring("TAGS:".length()), ","));
            } else if (trimmed.startsWith("CAUTIONS:")) {
                result.setCautions(splitValues(trimmed.substring("CAUTIONS:".length()), ";"));
            }
        }
        if (CollectionUtils.isEmpty(result.getTags())) {
            result.setTags(new ArrayList<>());
        }
        if (CollectionUtils.isEmpty(result.getCautions())) {
            result.setCautions(new ArrayList<>());
        }
        return result;
    }

    private AssetSummaryResult fallbackSummary(CodeAsset asset, ParsedCodeAsset parsedCodeAsset) {
        AssetSummaryResult result = new AssetSummaryResult();
        int methodCount = parsedCodeAsset.getChunks() == null ? 0 : parsedCodeAsset.getChunks().size();
        result.setSummary(asset.getAssetName() + " 是一个 " + asset.getLanguage() + " 代码资产，当前已解析出 " + methodCount + " 个可检索代码片段。配置 LangChain4j API Key 后会生成更完整的使用场景和复用说明。");
        result.setTags(buildTags(asset));
        result.setCautions(buildCautions());
        return result;
    }

    private List<String> buildTags(CodeAsset asset) {
        List<String> tags = new ArrayList<>();
        tags.add(asset.getLanguage());
        if (StringUtils.hasText(asset.getFramework())) {
            tags.add(asset.getFramework());
        }
        tags.add("代码资产");
        tags.add("待接入AI总结");
        return tags;
    }

    private List<String> buildCautions() {
        List<String> cautions = new ArrayList<>();
        cautions.add("复用前请结合当前项目依赖和业务规则确认适配点。");
        cautions.add("TODO: 补充 app.langchain.api-key 后启用 LangChain4j 自动总结。");
        return cautions;
    }

    private String formatStructure(CodeStructureNodeVO node) {
        return node.getNodeType() + " " + node.getNodePath();
    }

    private String formatChunk(ParsedCodeChunk chunk) {
        String code = chunk.getCodeChunk() == null ? "" : chunk.getCodeChunk();
        return chunk.getClassName() + "/" + chunk.getMethodName() + "\n" + code.substring(0, Math.min(code.length(), 1200));
    }

    private List<String> splitValues(String value, String delimiter) {
        return Arrays.stream(value.split(delimiter))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .limit(8)
                .collect(Collectors.toList());
    }

    private String valueOrEmpty(String value) {
        return StringUtils.hasText(value) ? value : "未填写";
    }
}
