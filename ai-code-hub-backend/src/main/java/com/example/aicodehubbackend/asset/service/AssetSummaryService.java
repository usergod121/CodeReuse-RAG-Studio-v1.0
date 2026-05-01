package com.example.aicodehubbackend.asset.service;

import com.example.aicodehubbackend.asset.model.entity.CodeAsset;
import com.example.aicodehubbackend.asset.model.support.AssetSummaryResult;
import com.example.aicodehubbackend.asset.model.support.ParsedCodeAsset;

public interface AssetSummaryService {

    AssetSummaryResult summarize(CodeAsset asset, ParsedCodeAsset parsedCodeAsset);
}
