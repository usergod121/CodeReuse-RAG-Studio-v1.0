package com.example.aicodehubbackend.search.model.dto;

public class SearchClickRequest {

    private String searchId;
    private String query;
    private Long assetId;
    private Integer rankNo;

    public String getSearchId() { return searchId; }
    public void setSearchId(String searchId) { this.searchId = searchId; }
    public String getQuery() { return query; }
    public void setQuery(String query) { this.query = query; }
    public Long getAssetId() { return assetId; }
    public void setAssetId(Long assetId) { this.assetId = assetId; }
    public Integer getRankNo() { return rankNo; }
    public void setRankNo(Integer rankNo) { this.rankNo = rankNo; }
}
