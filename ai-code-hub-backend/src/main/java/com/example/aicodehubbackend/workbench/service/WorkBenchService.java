package com.example.aicodehubbackend.workbench.service;

import com.example.aicodehubbackend.workbench.model.dto.WorkBenchRecentAssetQueryRequest;
import com.example.aicodehubbackend.workbench.model.dto.WorkBenchTaskQueryRequest;
import com.example.aicodehubbackend.workbench.model.vo.PageVO;
import com.example.aicodehubbackend.workbench.model.vo.WorkBenchAssetVO;
import com.example.aicodehubbackend.workbench.model.vo.WorkBenchMetricsVO;
import com.example.aicodehubbackend.workbench.model.vo.WorkBenchRecommendationsVO;
import com.example.aicodehubbackend.workbench.model.vo.WorkBenchTaskVO;
import com.example.aicodehubbackend.workbench.model.vo.WorkbenchOverviewResponse;

import java.util.List;

public interface WorkBenchService {

    WorkbenchOverviewResponse getOverview();

    PageVO<WorkBenchTaskVO> getTasks(WorkBenchTaskQueryRequest request);

    List<WorkBenchAssetVO> getRecentAssets(WorkBenchRecentAssetQueryRequest request);

    WorkBenchRecommendationsVO getRecommendations();

    WorkBenchMetricsVO getMetrics();
}
