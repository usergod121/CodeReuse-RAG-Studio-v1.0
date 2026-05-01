package com.example.aicodehubbackend.workbench.controller;

import com.example.aicodehubbackend.common.result.Result;
import com.example.aicodehubbackend.workbench.model.dto.WorkBenchRecentAssetQueryRequest;
import com.example.aicodehubbackend.workbench.model.dto.WorkBenchTaskQueryRequest;
import com.example.aicodehubbackend.workbench.model.vo.PageVO;
import com.example.aicodehubbackend.workbench.model.vo.WorkBenchAssetVO;
import com.example.aicodehubbackend.workbench.model.vo.WorkBenchMetricsVO;
import com.example.aicodehubbackend.workbench.model.vo.WorkBenchRecommendationsVO;
import com.example.aicodehubbackend.workbench.model.vo.WorkBenchTaskVO;
import com.example.aicodehubbackend.workbench.model.vo.WorkbenchOverviewResponse;
import com.example.aicodehubbackend.workbench.service.WorkBenchService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/v1/workbench")
public class WorkBenchController {

    private final WorkBenchService workBenchService;

    public WorkBenchController(WorkBenchService workBenchService) {
        this.workBenchService = workBenchService;
    }

    @GetMapping("/overview")
    public Result<WorkbenchOverviewResponse> getOverview() {
        log.debug("访问工作台概览接口");
        return Result.success(workBenchService.getOverview());
    }

    @GetMapping("/tasks")
    public Result<PageVO<WorkBenchTaskVO>> getTasks(WorkBenchTaskQueryRequest request) {
        log.debug("访问工作台任务接口");
        return Result.success(workBenchService.getTasks(request));
    }

    @GetMapping("/assets/recent")
    public Result<List<WorkBenchAssetVO>> getRecentAssets(WorkBenchRecentAssetQueryRequest request) {
        log.debug("访问工作台最近资产接口");
        return Result.success(workBenchService.getRecentAssets(request));
    }

    @GetMapping("/recommendations")
    public Result<WorkBenchRecommendationsVO> getRecommendations() {
        log.debug("访问工作台推荐接口");
        return Result.success(workBenchService.getRecommendations());
    }

    @GetMapping("/metrics")
    public Result<WorkBenchMetricsVO> getMetrics() {
        log.debug("访问工作台指标接口");
        return Result.success(workBenchService.getMetrics());
    }
}
