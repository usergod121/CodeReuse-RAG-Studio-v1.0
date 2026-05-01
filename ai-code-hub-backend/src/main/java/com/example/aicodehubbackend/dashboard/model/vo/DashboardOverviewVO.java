package com.example.aicodehubbackend.dashboard.model.vo;

import java.util.List;

public class DashboardOverviewVO {

    private List<DashboardMetricVO> metrics;
    private List<DashboardTrendPointVO> trendData;
    private List<DashboardHotAssetVO> hotAssets;
    private List<String> hotQueries;
    private String activeRange;

    public List<DashboardMetricVO> getMetrics() {
        return metrics;
    }

    public void setMetrics(List<DashboardMetricVO> metrics) {
        this.metrics = metrics;
    }

    public List<DashboardTrendPointVO> getTrendData() {
        return trendData;
    }

    public void setTrendData(List<DashboardTrendPointVO> trendData) {
        this.trendData = trendData;
    }

    public List<DashboardHotAssetVO> getHotAssets() {
        return hotAssets;
    }

    public void setHotAssets(List<DashboardHotAssetVO> hotAssets) {
        this.hotAssets = hotAssets;
    }

    public List<String> getHotQueries() {
        return hotQueries;
    }

    public void setHotQueries(List<String> hotQueries) {
        this.hotQueries = hotQueries;
    }

    public String getActiveRange() {
        return activeRange;
    }

    public void setActiveRange(String activeRange) {
        this.activeRange = activeRange;
    }
}
