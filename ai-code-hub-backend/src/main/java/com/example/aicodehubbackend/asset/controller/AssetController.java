package com.example.aicodehubbackend.asset.controller;

import com.example.aicodehubbackend.asset.model.dto.AssetReuseRequest;
import com.example.aicodehubbackend.asset.model.dto.AssetTaskQueryRequest;
import com.example.aicodehubbackend.asset.model.dto.AssetVoteRequest;
import com.example.aicodehubbackend.asset.model.dto.UploadAssetRequest;
import com.example.aicodehubbackend.asset.model.vo.AssetDetailVO;
import com.example.aicodehubbackend.asset.model.vo.AssetFeedbackSummaryVO;
import com.example.aicodehubbackend.asset.model.vo.AssetTaskVO;
import com.example.aicodehubbackend.asset.model.vo.UploadAssetResponse;
import com.example.aicodehubbackend.asset.service.AssetService;
import com.example.aicodehubbackend.common.result.Result;
import com.example.aicodehubbackend.workbench.model.vo.PageVO;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/v1/assets")
public class AssetController {

    private final AssetService assetService;

    public AssetController(AssetService assetService) {
        this.assetService = assetService;
    }

    @PostMapping("/upload")
    public Result<UploadAssetResponse> upload(@RequestBody UploadAssetRequest request) {
        return Result.success(assetService.upload(request));
    }

    @GetMapping("/tasks/{taskId}")
    public Result<AssetTaskVO> getTask(@PathVariable String taskId) {
        return Result.success(assetService.getTask(taskId));
    }

    @GetMapping("/tasks")
    public Result<PageVO<AssetTaskVO>> getTasks(AssetTaskQueryRequest request) {
        return Result.success(assetService.getTasks(request));
    }

    @GetMapping("/{assetId}")
    public Result<AssetDetailVO> getAssetDetail(@PathVariable Long assetId) {
        return Result.success(assetService.getAssetDetail(assetId));
    }

    @GetMapping("/{assetId}/source/download")
    public ResponseEntity<String> downloadSource(@PathVariable Long assetId) {
        AssetDetailVO detail = assetService.getAssetSource(assetId);
        String filename = detail.getAssetName() == null ? "asset-" + assetId + ".txt" : detail.getAssetName();
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "plain", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename, StandardCharsets.UTF_8).build().toString())
                .body(detail.getCodeContent() == null ? "" : detail.getCodeContent());
    }

    @PostMapping("/{assetId}/vote")
    public Result<AssetFeedbackSummaryVO> vote(@PathVariable Long assetId, @RequestBody AssetVoteRequest request) {
        return Result.success(assetService.vote(assetId, request));
    }

    @PostMapping("/{assetId}/reuse")
    public Result<AssetFeedbackSummaryVO> reuse(@PathVariable Long assetId, @RequestBody AssetReuseRequest request) {
        return Result.success(assetService.reuse(assetId, request));
    }
}
