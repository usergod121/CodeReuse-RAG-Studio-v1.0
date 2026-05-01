package com.example.aicodehubbackend.asset.service;

import com.example.aicodehubbackend.asset.model.dto.AssetReuseRequest;
import com.example.aicodehubbackend.asset.model.dto.AssetTaskQueryRequest;
import com.example.aicodehubbackend.asset.model.dto.AssetVoteRequest;
import com.example.aicodehubbackend.asset.model.dto.UploadAssetRequest;
import com.example.aicodehubbackend.asset.model.vo.AssetDetailVO;
import com.example.aicodehubbackend.asset.model.vo.AssetFeedbackSummaryVO;
import com.example.aicodehubbackend.asset.model.vo.AssetTaskVO;
import com.example.aicodehubbackend.asset.model.vo.UploadAssetResponse;
import com.example.aicodehubbackend.workbench.model.vo.PageVO;

public interface AssetService {

    UploadAssetResponse upload(UploadAssetRequest request);

    AssetTaskVO getTask(String taskId);

    PageVO<AssetTaskVO> getTasks(AssetTaskQueryRequest request);

    AssetDetailVO getAssetDetail(Long assetId);

    AssetDetailVO getAssetSource(Long assetId);

    AssetFeedbackSummaryVO vote(Long assetId, AssetVoteRequest request);

    AssetFeedbackSummaryVO reuse(Long assetId, AssetReuseRequest request);
}
