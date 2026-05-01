package com.example.aicodehubbackend.dashboard.controller;

import com.example.aicodehubbackend.common.result.Result;
import com.example.aicodehubbackend.dashboard.model.vo.DashboardOverviewVO;
import com.example.aicodehubbackend.dashboard.service.DashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/overview")
    public Result<DashboardOverviewVO> getOverview(@RequestParam(value = "range", required = false) String range) {
        return Result.success(dashboardService.getOverview(range));
    }
}
