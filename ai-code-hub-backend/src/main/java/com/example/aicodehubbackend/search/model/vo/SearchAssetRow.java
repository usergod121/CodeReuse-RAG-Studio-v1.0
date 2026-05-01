package com.example.aicodehubbackend.search.model.vo;

public class SearchAssetRow {

    private Long assetId;
    private String assetName;
    private String language;
    private String department;
    private String summary;
    private String codeContent;
    private Long reuseCount;

    public Long getAssetId() { return assetId; }
    public void setAssetId(Long assetId) { this.assetId = assetId; }
    public String getAssetName() { return assetName; }
    public void setAssetName(String assetName) { this.assetName = assetName; }
    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public String getCodeContent() { return codeContent; }
    public void setCodeContent(String codeContent) { this.codeContent = codeContent; }
    public Long getReuseCount() { return reuseCount; }
    public void setReuseCount(Long reuseCount) { this.reuseCount = reuseCount; }
}
