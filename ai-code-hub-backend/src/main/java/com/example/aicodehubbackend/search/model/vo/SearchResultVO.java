package com.example.aicodehubbackend.search.model.vo;

import java.util.List;

public class SearchResultVO {

    private String id;
    private Long assetId;
    private String title;
    private String language;
    private String department;
    private Integer trust;
    private Long reuseCount;
    private List<String> matchReason;
    private String summary;
    private String code;
    private List<String> tree;
    private List<String> cautions;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public Long getAssetId() { return assetId; }
    public void setAssetId(Long assetId) { this.assetId = assetId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public Integer getTrust() { return trust; }
    public void setTrust(Integer trust) { this.trust = trust; }
    public Long getReuseCount() { return reuseCount; }
    public void setReuseCount(Long reuseCount) { this.reuseCount = reuseCount; }
    public List<String> getMatchReason() { return matchReason; }
    public void setMatchReason(List<String> matchReason) { this.matchReason = matchReason; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public List<String> getTree() { return tree; }
    public void setTree(List<String> tree) { this.tree = tree; }
    public List<String> getCautions() { return cautions; }
    public void setCautions(List<String> cautions) { this.cautions = cautions; }
}
