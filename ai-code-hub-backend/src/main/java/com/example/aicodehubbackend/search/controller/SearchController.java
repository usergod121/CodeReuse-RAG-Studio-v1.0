package com.example.aicodehubbackend.search.controller;

import com.example.aicodehubbackend.common.result.Result;
import com.example.aicodehubbackend.search.model.dto.SearchClickRequest;
import com.example.aicodehubbackend.search.model.dto.SearchHybridRequest;
import com.example.aicodehubbackend.search.model.vo.SearchHistoryItemVO;
import com.example.aicodehubbackend.search.model.vo.SearchHybridResponse;
import com.example.aicodehubbackend.search.service.SearchService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/search")
public class SearchController {

    private final SearchService searchService;

    public SearchController(SearchService searchService) {
        this.searchService = searchService;
    }

    @PostMapping("/hybrid")
    public Result<SearchHybridResponse> hybridSearch(@RequestBody SearchHybridRequest request) {
        return Result.success(searchService.hybridSearch(request));
    }

    @PostMapping("/click")
    public Result<Void> recordClick(@RequestBody SearchClickRequest request) {
        searchService.recordClick(request);
        return Result.success(null);
    }

    @GetMapping("/history")
    public Result<List<SearchHistoryItemVO>> getHistory(@RequestParam(value = "limit", required = false) Integer limit) {
        return Result.success(searchService.listHistory(limit));
    }
}
