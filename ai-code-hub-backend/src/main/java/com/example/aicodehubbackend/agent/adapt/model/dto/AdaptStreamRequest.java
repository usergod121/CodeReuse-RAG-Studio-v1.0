package com.example.aicodehubbackend.agent.adapt.model.dto;

public class AdaptStreamRequest {

    private Long assetId;
    private String projectContext;
    private Boolean preferFullCode;

    public Long getAssetId() { return assetId; }
    public void setAssetId(Long assetId) { this.assetId = assetId; }
    public String getProjectContext() { return projectContext; }
    public void setProjectContext(String projectContext) { this.projectContext = projectContext; }
    public Boolean getPreferFullCode() { return preferFullCode; }
    public void setPreferFullCode(Boolean preferFullCode) { this.preferFullCode = preferFullCode; }
}
