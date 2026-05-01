package com.example.aicodehubbackend.asset.service;

public interface AssetIngestPipelineService {

    void processAsync(Long assetId, String taskId);
}
