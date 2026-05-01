package com.example.aicodehubbackend.workbench.model.dto;

import lombok.Data;

@Data
public class WorkBenchRecentAssetQueryRequest {
    private String type = "UPLOADED";
    private Integer limit = 6;
}
