package com.example.aicodehubbackend.search.service;

import com.example.aicodehubbackend.search.model.dto.SearchClickRequest;
import com.example.aicodehubbackend.search.model.dto.SearchHybridRequest;
import com.example.aicodehubbackend.search.model.vo.SearchHistoryItemVO;
import com.example.aicodehubbackend.search.model.vo.SearchHybridResponse;

import java.util.List;

public interface SearchService {

    SearchHybridResponse hybridSearch(SearchHybridRequest request);

    void recordClick(SearchClickRequest request);

    List<SearchHistoryItemVO> listHistory(Integer limit);
}
