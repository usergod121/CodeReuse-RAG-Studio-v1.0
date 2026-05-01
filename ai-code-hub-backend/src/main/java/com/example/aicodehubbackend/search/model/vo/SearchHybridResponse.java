package com.example.aicodehubbackend.search.model.vo;

import java.util.List;

public class SearchHybridResponse {

    private String searchId;
    private List<SearchResultVO> list;
    private Long total;
    private Integer pageNum;
    private Integer pageSize;

    public String getSearchId() { return searchId; }
    public void setSearchId(String searchId) { this.searchId = searchId; }
    public List<SearchResultVO> getList() { return list; }
    public void setList(List<SearchResultVO> list) { this.list = list; }
    public Long getTotal() { return total; }
    public void setTotal(Long total) { this.total = total; }
    public Integer getPageNum() { return pageNum; }
    public void setPageNum(Integer pageNum) { this.pageNum = pageNum; }
    public Integer getPageSize() { return pageSize; }
    public void setPageSize(Integer pageSize) { this.pageSize = pageSize; }
}
