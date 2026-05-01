package com.example.aicodehubbackend.dashboard.model.vo;

public class DashboardTrendPointVO {

    private String name;
    private Long reuse;
    private Long upload;

    public DashboardTrendPointVO() {
    }

    public DashboardTrendPointVO(String name, Long reuse, Long upload) {
        this.name = name;
        this.reuse = reuse;
        this.upload = upload;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Long getReuse() {
        return reuse;
    }

    public void setReuse(Long reuse) {
        this.reuse = reuse;
    }

    public Long getUpload() {
        return upload;
    }

    public void setUpload(Long upload) {
        this.upload = upload;
    }
}
