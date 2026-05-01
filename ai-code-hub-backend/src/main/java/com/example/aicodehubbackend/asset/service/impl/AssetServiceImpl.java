package com.example.aicodehubbackend.asset.service.impl;

import com.example.aicodehubbackend.asset.constant.AssetConstants;
import com.example.aicodehubbackend.asset.mapper.AssetMapper;
import com.example.aicodehubbackend.asset.model.dto.AssetReuseRequest;
import com.example.aicodehubbackend.asset.model.dto.AssetTaskQueryRequest;
import com.example.aicodehubbackend.asset.model.dto.AssetVoteRequest;
import com.example.aicodehubbackend.asset.model.dto.UploadAssetRequest;
import com.example.aicodehubbackend.asset.model.entity.AssetIngestTask;
import com.example.aicodehubbackend.asset.model.entity.CodeAsset;
import com.example.aicodehubbackend.asset.model.vo.AssetDetailVO;
import com.example.aicodehubbackend.asset.model.vo.AssetFeedbackSummaryVO;
import com.example.aicodehubbackend.asset.model.vo.AssetTaskVO;
import com.example.aicodehubbackend.asset.model.vo.UploadAssetResponse;
import com.example.aicodehubbackend.asset.service.AssetIngestPipelineService;
import com.example.aicodehubbackend.asset.service.AssetService;
import com.example.aicodehubbackend.common.exception.BusinessException;
import com.example.aicodehubbackend.common.redis.RedisBehaviorService;
import com.example.aicodehubbackend.common.result.ResultCode;
import com.example.aicodehubbackend.common.util.UserContext;
import com.example.aicodehubbackend.user.entity.SysUser;
import com.example.aicodehubbackend.user.mapper.SysUserMapper;
import com.example.aicodehubbackend.workbench.model.vo.PageVO;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.UUID;

@Service
public class AssetServiceImpl implements AssetService {

    private static final String FEEDBACK_TYPE_LIKE = "LIKE";
    private static final String FEEDBACK_TYPE_REPORT = "REPORT";
    private static final String FEEDBACK_TYPE_REUSE = "REUSE";
    private static final String REUSE_SOURCE_SEARCH = "SEARCH";

    private final AssetMapper assetMapper;
    private final SysUserMapper sysUserMapper;
    private final AssetIngestPipelineService assetIngestPipelineService;
    private final RedisBehaviorService redisBehaviorService;

    public AssetServiceImpl(AssetMapper assetMapper,
                            SysUserMapper sysUserMapper,
                            AssetIngestPipelineService assetIngestPipelineService,
                            RedisBehaviorService redisBehaviorService) {
        this.assetMapper = assetMapper;
        this.sysUserMapper = sysUserMapper;
        this.assetIngestPipelineService = assetIngestPipelineService;
        this.redisBehaviorService = redisBehaviorService;
    }

    @Override
    @Transactional
    public UploadAssetResponse upload(UploadAssetRequest request) {
        Long userId = currentUserId();
        validateUploadRequest(request);
        SysUser user = currentUser(userId);

        CodeAsset asset = new CodeAsset();
        asset.setAssetName(request.getAssetName().trim());
        asset.setLanguage(request.getLanguage().trim());
        asset.setDepartment(StringUtils.hasText(request.getDepartment()) ? request.getDepartment().trim() : AssetConstants.DEFAULT_DEPARTMENT);
        asset.setSourceType(AssetConstants.SOURCE_TYPE_MANUAL_UPLOAD);
        asset.setCodeContent(request.getCodeContent().trim());
        asset.setSummary("等待解析");
        asset.setFramework(trimToNull(request.getFramework()));
        asset.setFilePath(trimToNull(request.getFilePath()));
        asset.setStatus(AssetConstants.ASSET_STATUS_PROCESSING);
        asset.setCreatedBy(userId);
        assetMapper.insertCodeAsset(asset);

        String taskId = generateTaskId();
        AssetIngestTask task = new AssetIngestTask();
        task.setTaskId(taskId);
        task.setTaskType(AssetConstants.TASK_TYPE_ASSET_INGEST);
        task.setAssetId(asset.getId());
        task.setAssetName(asset.getAssetName());
        task.setLanguage(asset.getLanguage());
        task.setOwnerName(displayName(user));
        task.setStatus(AssetConstants.TASK_STATUS_PENDING);
        task.setProgress(AssetConstants.PROGRESS_SUBMITTED);
        task.setCurrentStage(AssetConstants.STAGE_SUBMITTED);
        task.setCurrentStageDesc("已提交");
        task.setSummary("等待解析");
        task.setCreatedBy(userId);
        assetMapper.insertAssetIngestTask(task);

        Long assetId = asset.getId();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                assetIngestPipelineService.processAsync(assetId, taskId);
            }
        });
        return new UploadAssetResponse(taskId);
    }

    @Override
    public AssetTaskVO getTask(String taskId) {
        if (!StringUtils.hasText(taskId)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "taskId is required");
        }
        AssetTaskVO task = assetMapper.selectTaskByTaskIdAndUserId(taskId, currentUserId());
        if (task == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "task not found");
        }
        fillTaskTags(task);
        return task;
    }

    @Override
    public PageVO<AssetTaskVO> getTasks(AssetTaskQueryRequest request) {
        Long userId = currentUserId();
        AssetTaskQueryRequest query = request == null ? new AssetTaskQueryRequest() : request;
        int pageNum = normalizePageNum(query.getPageNum());
        int pageSize = normalizePageSize(query.getPageSize());
        int offset = (pageNum - 1) * pageSize;
        String status = trimToNull(query.getStatus());

        PageVO<AssetTaskVO> page = new PageVO<>();
        page.setList(assetMapper.selectTasksByUserId(userId, status, offset, pageSize));
        page.setTotal(assetMapper.countTasksByUserId(userId, status));
        page.setPageNum(pageNum);
        page.setPageSize(pageSize);
        page.getList().forEach(this::fillTaskTags);
        return page;
    }

    @Override
    public AssetDetailVO getAssetDetail(Long assetId) {
        if (assetId == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "assetId is required");
        }
        AssetDetailVO detail = assetMapper.selectAssetDetailByAssetIdAndUserId(assetId, currentUserId());
        if (detail == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "asset not found");
        }
        detail.setTags(assetMapper.selectTagsByAssetId(assetId));
        detail.setStructures(assetMapper.selectStructuresByAssetId(assetId));
        detail.setCautions(assetMapper.selectCautionsByAssetId(assetId));
        return detail;
    }

    @Override
    public AssetDetailVO getAssetSource(Long assetId) {
        return getAssetDetail(assetId);
    }

    @Override
    @Transactional
    public AssetFeedbackSummaryVO vote(Long assetId, AssetVoteRequest request) {
        Long userId = currentUserId();
        ensureReadableAsset(assetId);
        String feedbackType = normalizeFeedbackType(request);
        assetMapper.ensureAssetFeedbackStat(assetId);
        Integer currentValue = assetMapper.selectAssetFeedbackValue(assetId, userId, feedbackType);
        boolean nextLiked;
        if (currentValue == null) {
            assetMapper.insertAssetFeedbackRecord(assetId, userId, feedbackType);
            assetMapper.increaseLikeCount(assetId, 1);
            redisBehaviorService.setLiked(assetId, userId, true);
            redisBehaviorService.increaseLikeCount(assetId, 1);
            nextLiked = true;
        } else if (currentValue == 1) {
            assetMapper.updateAssetFeedbackValue(assetId, userId, feedbackType, 0);
            assetMapper.increaseLikeCount(assetId, -1);
            redisBehaviorService.setLiked(assetId, userId, false);
            redisBehaviorService.increaseLikeCount(assetId, -1);
            nextLiked = false;
        } else {
            assetMapper.updateAssetFeedbackValue(assetId, userId, feedbackType, 1);
            assetMapper.increaseLikeCount(assetId, 1);
            redisBehaviorService.setLiked(assetId, userId, true);
            redisBehaviorService.increaseLikeCount(assetId, 1);
            nextLiked = true;
        }
        redisBehaviorService.evictDashboardOverview();
        AssetFeedbackSummaryVO summary = feedbackSummary(assetId, userId);
        summary.setLiked(nextLiked);
        Long cachedLikeCount = redisBehaviorService.getLikeCount(assetId);
        if (cachedLikeCount != null) {
            summary.setLikeCount(cachedLikeCount);
        }
        return summary;
    }

    @Override
    @Transactional
    public AssetFeedbackSummaryVO reuse(Long assetId, AssetReuseRequest request) {
        Long userId = currentUserId();
        ensureReadableAsset(assetId);
        assetMapper.ensureAssetFeedbackStat(assetId);
        Integer currentValue = assetMapper.selectAssetFeedbackValue(assetId, userId, FEEDBACK_TYPE_REUSE);
        boolean nextReused;
        if (currentValue == null) {
            assetMapper.insertAssetFeedbackRecord(assetId, userId, FEEDBACK_TYPE_REUSE);
            assetMapper.increaseReuseCount(assetId, 1);
            redisBehaviorService.setReused(assetId, userId, true);
            redisBehaviorService.increaseReuseCount(assetId, 1);
            nextReused = true;
        } else if (currentValue == 1) {
            assetMapper.updateAssetFeedbackValue(assetId, userId, FEEDBACK_TYPE_REUSE, 0);
            assetMapper.increaseReuseCount(assetId, -1);
            redisBehaviorService.setReused(assetId, userId, false);
            redisBehaviorService.increaseReuseCount(assetId, -1);
            nextReused = false;
        } else {
            assetMapper.updateAssetFeedbackValue(assetId, userId, FEEDBACK_TYPE_REUSE, 1);
            assetMapper.increaseReuseCount(assetId, 1);
            redisBehaviorService.setReused(assetId, userId, true);
            redisBehaviorService.increaseReuseCount(assetId, 1);
            nextReused = true;
        }
        redisBehaviorService.evictDashboardOverview();
        AssetFeedbackSummaryVO summary = feedbackSummary(assetId, userId);
        summary.setReused(nextReused);
        Long cachedReuseCount = redisBehaviorService.getReuseCount(assetId);
        if (cachedReuseCount != null) {
            summary.setReuseCount(cachedReuseCount);
        }
        return summary;
    }

    private void validateUploadRequest(UploadAssetRequest request) {
        if (request == null || !StringUtils.hasText(request.getAssetName()) || !StringUtils.hasText(request.getLanguage()) || !StringUtils.hasText(request.getCodeContent())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "assetName, language and codeContent are required");
        }
    }

    private void fillTaskTags(AssetTaskVO task) {
        task.setTags(task.getAssetId() == null ? Collections.emptyList() : assetMapper.selectTagsByAssetId(task.getAssetId()));
    }

    private void ensureReadableAsset(Long assetId) {
        getAssetDetail(assetId);
    }

    private AssetFeedbackSummaryVO feedbackSummary(Long assetId, Long userId) {
        AssetFeedbackSummaryVO summary = assetMapper.selectAssetFeedbackSummary(assetId, userId);
        if (summary == null) {
            AssetFeedbackSummaryVO empty = new AssetFeedbackSummaryVO();
            empty.setAssetId(assetId);
            empty.setLikeCount(0L);
            empty.setReportCount(0L);
            empty.setReuseCount(0L);
            empty.setLiked(false);
            empty.setReported(false);
            return empty;
        }
        return summary;
    }

    private String normalizeFeedbackType(AssetVoteRequest request) {
        if (request == null || !StringUtils.hasText(request.getFeedbackType())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "feedbackType is required");
        }
        String feedbackType = request.getFeedbackType().trim().toUpperCase();
        if (!FEEDBACK_TYPE_LIKE.equals(feedbackType) && !FEEDBACK_TYPE_REPORT.equals(feedbackType)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "feedbackType must be LIKE or REPORT");
        }
        return feedbackType;
    }

    private String normalizeReuseSource(AssetReuseRequest request) {
        if (request == null || !StringUtils.hasText(request.getReuseSource())) {
            return REUSE_SOURCE_SEARCH;
        }
        return request.getReuseSource().trim().toUpperCase();
    }

    private Long currentUserId() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        return userId;
    }

    private SysUser currentUser(Long userId) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "user not found");
        }
        return user;
    }

    private String displayName(SysUser user) {
        return StringUtils.hasText(user.getNickname()) ? user.getNickname() : user.getUsername();
    }

    private String generateTaskId() {
        return "TASK-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private int normalizePageNum(Integer pageNum) {
        return pageNum == null || pageNum <= 0 ? AssetConstants.DEFAULT_PAGE_NUM : pageNum;
    }

    private int normalizePageSize(Integer pageSize) {
        if (pageSize == null || pageSize <= 0) {
            return AssetConstants.DEFAULT_PAGE_SIZE;
        }
        return Math.min(pageSize, AssetConstants.MAX_PAGE_SIZE);
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
