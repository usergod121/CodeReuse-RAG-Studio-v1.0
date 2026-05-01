package com.example.aicodehubbackend.workbench.model.vo;

import lombok.Data;

import java.util.List;

@Data
public class WorkBenchRecommendationsVO {
    private List<WorkBenchHotAssetVO> hotAssets;
    private List<String> hotQueries;
    private List<WorkBenchActionVO> suggestedActions;
}
