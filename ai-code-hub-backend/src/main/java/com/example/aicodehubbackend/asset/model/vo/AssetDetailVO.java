package com.example.aicodehubbackend.asset.model.vo;

import java.time.LocalDateTime;
import java.util.List;

public class AssetDetailVO {

    private Long assetId;
    private String assetName;
    private String language;
    private String department;
    private String codeContent;
    private String summary;
    private String framework;
    private String filePath;
    private String status;
    private Long reuseCount;
    private List<String> tags;
    private List<CodeStructureNodeVO> structures;
    private List<String> cautions;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getAssetId() { return assetId; }
    public void setAssetId(Long assetId) { this.assetId = assetId; }
    public String getAssetName() { return assetName; }
    public void setAssetName(String assetName) { this.assetName = assetName; }
    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public String getCodeContent() { return codeContent; }
    public void setCodeContent(String codeContent) { this.codeContent = codeContent; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public String getFramework() { return framework; }
    public void setFramework(String framework) { this.framework = framework; }
    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getReuseCount() { return reuseCount; }
    public void setReuseCount(Long reuseCount) { this.reuseCount = reuseCount; }
    public List<String> getTags() { return tags; }
    public void setTags(List<String> tags) { this.tags = tags; }
    public List<CodeStructureNodeVO> getStructures() { return structures; }
    public void setStructures(List<CodeStructureNodeVO> structures) { this.structures = structures; }
    public List<String> getCautions() { return cautions; }
    public void setCautions(List<String> cautions) { this.cautions = cautions; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
