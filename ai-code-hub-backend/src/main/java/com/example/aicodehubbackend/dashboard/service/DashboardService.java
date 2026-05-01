package com.example.aicodehubbackend.dashboard.service;

import com.example.aicodehubbackend.dashboard.model.vo.DashboardOverviewVO;

public interface DashboardService {

    DashboardOverviewVO getOverview(String range);
}
