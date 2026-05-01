package com.example.aicodehubbackend.workbench.mapper;

import com.example.aicodehubbackend.workbench.model.vo.AssetTagRow;
import com.example.aicodehubbackend.workbench.model.vo.WorkBenchAssetVO;
import com.example.aicodehubbackend.workbench.model.vo.WorkBenchHotAssetVO;
import com.example.aicodehubbackend.workbench.model.vo.WorkBenchTaskVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface WorkBenchMapper {

    Long countOnlineAssets();

    Long countAssetsByCreatedBy(@Param("userId") Long userId);

    Long sumReuseCount();

    Long countRunningTasksByUserId(@Param("userId") Long userId);

    List<WorkBenchTaskVO> selectRecentTasksByUserId(@Param("userId") Long userId, @Param("limit") Integer limit);

    List<WorkBenchTaskVO> selectTasks(@Param("userId") Long userId,
                                      @Param("status") String status,
                                      @Param("taskType") String taskType,
                                      @Param("offset") Integer offset,
                                      @Param("pageSize") Integer pageSize);

    Long countTasks(@Param("userId") Long userId,
                    @Param("status") String status,
                    @Param("taskType") String taskType);

    List<WorkBenchAssetVO> selectRecentAssets(@Param("userId") Long userId,
                                              @Param("type") String type,
                                              @Param("limit") Integer limit);

    List<WorkBenchHotAssetVO> selectHotAssets(@Param("limit") Integer limit);

    List<String> selectHotQueries(@Param("limit") Integer limit);

    List<AssetTagRow> selectTagsByAssetIds(@Param("assetIds") List<Long> assetIds);
}
