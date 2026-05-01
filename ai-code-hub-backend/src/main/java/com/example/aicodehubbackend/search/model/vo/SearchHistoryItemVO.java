package com.example.aicodehubbackend.search.model.vo;

public class SearchHistoryItemVO {

    private String query;
    private String lastSearchedAt;

    public SearchHistoryItemVO() {
    }

    public SearchHistoryItemVO(String query, String lastSearchedAt) {
        this.query = query;
        this.lastSearchedAt = lastSearchedAt;
    }

    public String getQuery() {
        return query;
    }

    public void setQuery(String query) {
        this.query = query;
    }

    public String getLastSearchedAt() {
        return lastSearchedAt;
    }

    public void setLastSearchedAt(String lastSearchedAt) {
        this.lastSearchedAt = lastSearchedAt;
    }
}
