package com.example.aicodehubbackend.asset.mapper;

import com.example.aicodehubbackend.asset.model.entity.AssetIngestTask;
import com.example.aicodehubbackend.asset.model.entity.CodeAsset;
import com.example.aicodehubbackend.asset.model.vo.AssetDetailVO;
import com.example.aicodehubbackend.asset.model.vo.AssetFeedbackSummaryVO;
import com.example.aicodehubbackend.asset.model.vo.AssetTaskVO;
import com.example.aicodehubbackend.asset.model.vo.CodeStructureNodeVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AssetMapper {

    int insertCodeAsset(CodeAsset asset);

    int insertAssetIngestTask(AssetIngestTask task);

    CodeAsset selectCodeAssetById(@Param("assetId") Long assetId);

    AssetTaskVO selectTaskByTaskIdAndUserId(@Param("taskId") String taskId, @Param("userId") Long userId);

    List<AssetTaskVO> selectTasksByUserId(@Param("userId") Long userId,
                                          @Param("status") String status,
                                          @Param("offset") Integer offset,
                                          @Param("pageSize") Integer pageSize);

    Long countTasksByUserId(@Param("userId") Long userId, @Param("status") String status);

    List<String> selectTagsByAssetId(@Param("assetId") Long assetId);

    List<CodeStructureNodeVO> selectStructuresByAssetId(@Param("assetId") Long assetId);

    List<String> selectCautionsByAssetId(@Param("assetId") Long assetId);

    AssetDetailVO selectAssetDetailByAssetIdAndUserId(@Param("assetId") Long assetId, @Param("userId") Long userId);

    int updateTaskStage(@Param("taskId") String taskId,
                        @Param("status") String status,
                        @Param("progress") Integer progress,
                        @Param("currentStage") String currentStage,
                        @Param("currentStageDesc") String currentStageDesc);

    int updateTaskFailed(@Param("taskId") String taskId, @Param("errorMessage") String errorMessage);

    int updateCodeAssetParsedResult(@Param("assetId") Long assetId,
                                    @Param("summary") String summary,
                                    @Param("status") String status);

    int updateCodeAssetStatus(@Param("assetId") Long assetId, @Param("status") String status);

    int deleteTagsByAssetId(@Param("assetId") Long assetId);

    int insertTags(@Param("assetId") Long assetId, @Param("tags") List<String> tags);

    int deleteStructuresByAssetId(@Param("assetId") Long assetId);

    int insertStructures(@Param("assetId") Long assetId, @Param("structures") List<CodeStructureNodeVO> structures);

    int deleteCautionsByAssetId(@Param("assetId") Long assetId);

    int insertCautions(@Param("assetId") Long assetId, @Param("cautions") List<String> cautions);

    int ensureAssetFeedbackStat(@Param("assetId") Long assetId);

    int insertAssetFeedbackRecord(@Param("assetId") Long assetId,
                                  @Param("userId") Long userId,
                                  @Param("feedbackType") String feedbackType);

    int increaseLikeCount(@Param("assetId") Long assetId, @Param("delta") Integer delta);

    int increaseReportCount(@Param("assetId") Long assetId, @Param("delta") Integer delta);

    int countAssetFeedbackRecord(@Param("assetId") Long assetId,
                                 @Param("userId") Long userId,
                                 @Param("feedbackType") String feedbackType);

    Integer selectAssetFeedbackValue(@Param("assetId") Long assetId,
                                     @Param("userId") Long userId,
                                     @Param("feedbackType") String feedbackType);

    int updateAssetFeedbackValue(@Param("assetId") Long assetId,
                                 @Param("userId") Long userId,
                                 @Param("feedbackType") String feedbackType,
                                 @Param("feedbackValue") Integer feedbackValue);

    int increaseReuseCount(@Param("assetId") Long assetId, @Param("delta") Integer delta);

    AssetFeedbackSummaryVO selectAssetFeedbackSummary(@Param("assetId") Long assetId, @Param("userId") Long userId);
}
