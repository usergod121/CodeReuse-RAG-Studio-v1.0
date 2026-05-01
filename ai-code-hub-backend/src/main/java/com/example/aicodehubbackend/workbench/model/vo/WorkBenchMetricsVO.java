package com.example.aicodehubbackend.workbench.model.vo;

import lombok.Data;

@Data
public class WorkBenchMetricsVO {
    private Long assetCount;
    private Long myUploadCount;
    private Long teamReuseCount;
    private Long runningTaskCount;
}
