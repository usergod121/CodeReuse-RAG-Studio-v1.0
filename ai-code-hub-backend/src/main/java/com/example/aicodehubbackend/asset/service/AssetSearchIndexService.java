package com.example.aicodehubbackend.asset.service;

import com.example.aicodehubbackend.asset.model.entity.CodeAsset;
import com.example.aicodehubbackend.asset.model.support.AssetSummaryResult;
import com.example.aicodehubbackend.asset.model.support.ParsedCodeAsset;

public interface AssetSearchIndexService {

    void index(CodeAsset asset, ParsedCodeAsset parsedCodeAsset, AssetSummaryResult summaryResult);
}
