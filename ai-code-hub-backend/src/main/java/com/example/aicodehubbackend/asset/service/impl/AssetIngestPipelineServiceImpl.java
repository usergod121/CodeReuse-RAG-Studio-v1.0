package com.example.aicodehubbackend.asset.service.impl;

import com.example.aicodehubbackend.asset.constant.AssetConstants;
import com.example.aicodehubbackend.asset.mapper.AssetMapper;
import com.example.aicodehubbackend.asset.model.entity.CodeAsset;
import com.example.aicodehubbackend.asset.model.support.AssetSummaryResult;
import com.example.aicodehubbackend.asset.model.support.ParsedCodeAsset;
import com.example.aicodehubbackend.asset.service.AssetIngestPipelineService;
import com.example.aicodehubbackend.asset.service.AssetSearchIndexService;
import com.example.aicodehubbackend.asset.service.AssetSummaryService;
import com.example.aicodehubbackend.asset.service.AssetVectorService;
import com.example.aicodehubbackend.asset.service.CodeParseService;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

@Service
public class AssetIngestPipelineServiceImpl implements AssetIngestPipelineService {

    private final AssetMapper assetMapper;
    private final CodeParseService codeParseService;
    private final AssetSummaryService assetSummaryService;
    private final AssetVectorService assetVectorService;
    private final AssetSearchIndexService assetSearchIndexService;

    public AssetIngestPipelineServiceImpl(AssetMapper assetMapper,
                                          CodeParseService codeParseService,
                                          AssetSummaryService assetSummaryService,
                                          AssetVectorService assetVectorService,
                                          AssetSearchIndexService assetSearchIndexService) {
        this.assetMapper = assetMapper;
        this.codeParseService = codeParseService;
        this.assetSummaryService = assetSummaryService;
        this.assetVectorService = assetVectorService;
        this.assetSearchIndexService = assetSearchIndexService;
    }

    @Override
    @Async("assetIngestExecutor")
    @Transactional
    public void processAsync(Long assetId, String taskId) {
        // Upload returns taskId first; JavaParser/AI/ES/vector work runs here in the background.
        try {
            CodeAsset asset = assetMapper.selectCodeAssetById(assetId);
            if (asset == null) {
                throw new IllegalStateException("asset not found: " + assetId);
            }

            updateStage(taskId, AssetConstants.PROGRESS_AST_PARSING, AssetConstants.STAGE_AST_PARSING, "AST 解析中");
            ParsedCodeAsset parsed = codeParseService.parse(assetId, asset.getCodeContent());
            assetMapper.deleteStructuresByAssetId(assetId);
            if (!CollectionUtils.isEmpty(parsed.getStructures())) {
                assetMapper.insertStructures(assetId, parsed.getStructures());
            }

            updateStage(taskId, AssetConstants.PROGRESS_LLM_SUMMARIZING, AssetConstants.STAGE_LLM_SUMMARIZING, "AI 总结中");
            AssetSummaryResult summary = assetSummaryService.summarize(asset, parsed);
            assetMapper.updateCodeAssetParsedResult(assetId, summary.getSummary(), AssetConstants.ASSET_STATUS_PROCESSING);
            assetMapper.deleteTagsByAssetId(assetId);
            if (!CollectionUtils.isEmpty(summary.getTags())) {
                assetMapper.insertTags(assetId, summary.getTags());
            }
            assetMapper.deleteCautionsByAssetId(assetId);
            if (!CollectionUtils.isEmpty(summary.getCautions())) {
                assetMapper.insertCautions(assetId, summary.getCautions());
            }

            updateStage(taskId, AssetConstants.PROGRESS_VECTORIZING, AssetConstants.STAGE_VECTORIZING, "向量化中");
            assetVectorService.store(asset, parsed);

            updateStage(taskId, AssetConstants.PROGRESS_PERSISTING, AssetConstants.STAGE_PERSISTING, "入库中");
            asset.setSummary(summary.getSummary());
            assetSearchIndexService.index(asset, parsed, summary);

            assetMapper.updateCodeAssetStatus(assetId, AssetConstants.ASSET_STATUS_ONLINE);
            assetMapper.updateTaskStage(taskId, AssetConstants.TASK_STATUS_SUCCESS, AssetConstants.PROGRESS_COMPLETED, AssetConstants.STAGE_COMPLETED, "已完成");
        } catch (Exception exception) {
            assetMapper.updateTaskFailed(taskId, truncateError(exception.getMessage()));
            assetMapper.updateCodeAssetStatus(assetId, AssetConstants.ASSET_STATUS_FAILED);
        }
    }

    private void updateStage(String taskId, Integer progress, String stage, String stageDesc) {
        assetMapper.updateTaskStage(taskId, AssetConstants.TASK_STATUS_PROCESSING, progress, stage, stageDesc);
    }

    private String truncateError(String message) {
        if (message == null) {
            return "unknown asset ingest error";
        }
        return message.length() <= 480 ? message : message.substring(0, 480);
    }
}
