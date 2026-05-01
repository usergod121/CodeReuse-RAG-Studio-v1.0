package com.example.aicodehubbackend.asset.service;

import com.example.aicodehubbackend.asset.model.support.ParsedCodeAsset;

public interface CodeParseService {

    ParsedCodeAsset parse(Long assetId, String codeContent);
}
