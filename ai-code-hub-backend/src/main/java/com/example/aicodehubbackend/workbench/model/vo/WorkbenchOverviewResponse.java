package com.example.aicodehubbackend.workbench.model.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class WorkbenchOverviewResponse {
    private WorkBenchUserVO user;
    private List<WorkBenchActionVO> quickActions;
    private WorkBenchMetricsVO metrics;
    private List<WorkBenchTaskVO> recentTasks;
    private List<WorkBenchAssetVO> recentAssets;
    private WorkBenchRecommendationsVO recommendations;
}
