package com.example.aicodehubbackend.workbench.model.vo;

import lombok.Data;

@Data
public class WorkBenchHotAssetVO {
    private Long assetId;
    private String assetName;
    private String language;
    private Long reuseCount;
    private String summary;
}
