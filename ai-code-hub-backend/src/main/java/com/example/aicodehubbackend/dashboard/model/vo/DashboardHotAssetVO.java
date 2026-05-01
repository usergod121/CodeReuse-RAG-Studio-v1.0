package com.example.aicodehubbackend.dashboard.model.vo;

public class DashboardHotAssetVO {

    private Long assetId;
    private String assetName;
    private String department;
    private Long reuseCount;

    public Long getAssetId() {
        return assetId;
    }

    public void setAssetId(Long assetId) {
        this.assetId = assetId;
    }

    public String getAssetName() {
        return assetName;
    }

    public void setAssetName(String assetName) {
        this.assetName = assetName;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public Long getReuseCount() {
        return reuseCount;
    }

    public void setReuseCount(Long reuseCount) {
        this.reuseCount = reuseCount;
    }
}
