package com.example.aicodehubbackend.workbench.model.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class WorkBenchAssetVO {
    private Long assetId;
    private String assetName;
    private String language;
    private String department;
    private String status;
    private String summary;
    private List<String> tags;
    private Long reuseCount;
    private LocalDateTime updatedAt;
}
