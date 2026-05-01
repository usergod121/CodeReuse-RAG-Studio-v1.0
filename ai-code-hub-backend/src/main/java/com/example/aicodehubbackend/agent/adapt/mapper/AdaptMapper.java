package com.example.aicodehubbackend.agent.adapt.mapper;

import com.example.aicodehubbackend.agent.adapt.model.vo.AdaptTaskVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface AdaptMapper {

    int insertTask(@Param("taskId") String taskId,
                   @Param("assetId") Long assetId,
                   @Param("userId") Long userId,
                   @Param("projectContext") String projectContext,
                   @Param("inputCode") String inputCode,
                   @Param("status") String status);

    int updateTaskStatus(@Param("taskId") String taskId, @Param("status") String status);

    int updateTaskSuccess(@Param("taskId") String taskId, @Param("outputCode") String outputCode);

    int updateTaskFailed(@Param("taskId") String taskId, @Param("errorMessage") String errorMessage);

    AdaptTaskVO selectTaskByTaskIdAndUserId(@Param("taskId") String taskId, @Param("userId") Long userId);
}
