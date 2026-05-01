package com.example.aicodehubbackend.workbench.model.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class WorkBenchTaskVO {
    private String taskId;
    private String taskType;
    private Long assetId;
    private String assetName;
    private String status;
    private Integer progress;
    private String currentStage;
    private String currentStageDesc;
    private String errorMessage;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
