package com.example.aicodehubbackend.asset.service.impl;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.ElasticsearchException;
import co.elastic.clients.elasticsearch._types.mapping.Property;
import com.example.aicodehubbackend.asset.model.entity.CodeAsset;
import com.example.aicodehubbackend.asset.model.support.AssetSummaryResult;
import com.example.aicodehubbackend.asset.model.support.ParsedCodeAsset;
import com.example.aicodehubbackend.asset.model.support.ParsedCodeChunk;
import com.example.aicodehubbackend.asset.service.AssetSearchIndexService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
public class ElasticsearchAssetSearchIndexServiceImpl implements AssetSearchIndexService {

    private final ElasticsearchClient elasticsearchClient;
    private final String assetIndex;

    public ElasticsearchAssetSearchIndexServiceImpl(ElasticsearchClient elasticsearchClient,
                                                    @Value("${app.elasticsearch.asset-index}") String assetIndex) {
        this.elasticsearchClient = elasticsearchClient;
        this.assetIndex = assetIndex;
    }

    @Override
    public void index(CodeAsset asset, ParsedCodeAsset parsedCodeAsset, AssetSummaryResult summaryResult) {
        ensureIndex();
        for (ParsedCodeChunk chunk : parsedCodeAsset.getChunks()) {
            Map<String, Object> document = new HashMap<>();
            document.put("assetId", asset.getId());
            document.put("chunkId", chunk.getChunkId());
            document.put("assetName", asset.getAssetName());
            document.put("language", asset.getLanguage());
            document.put("department", asset.getDepartment());
            document.put("framework", asset.getFramework());
            document.put("filePath", asset.getFilePath());
            document.put("tags", summaryResult.getTags());
            document.put("cautions", summaryResult.getCautions());
            document.put("summary", summaryResult.getSummary());
            document.put("className", chunk.getClassName());
            document.put("methodName", chunk.getMethodName());
            document.put("codeChunk", chunk.getCodeChunk());
            document.put("searchText", buildSearchText(asset, chunk, summaryResult));
            document.put("updatedAt", LocalDateTime.now().toString());
            writeDocument(asset.getId() + "#" + chunk.getChunkId(), document);
        }
    }

    private void ensureIndex() {
        try {
            boolean exists = elasticsearchClient.indices().exists(request -> request.index(assetIndex)).value();
            if (!exists) {
                Map<String, Property> properties = new HashMap<>();
                properties.put("assetId", Property.of(property -> property.long_(value -> value)));
                properties.put("chunkId", Property.of(property -> property.keyword(value -> value)));
                properties.put("assetName", Property.of(property -> property.text(value -> value.fields("keyword", field -> field.keyword(keyword -> keyword)))));
                properties.put("language", Property.of(property -> property.keyword(value -> value)));
                properties.put("department", Property.of(property -> property.keyword(value -> value)));
                properties.put("framework", Property.of(property -> property.keyword(value -> value)));
                properties.put("filePath", Property.of(property -> property.keyword(value -> value)));
                properties.put("tags", Property.of(property -> property.keyword(value -> value)));
                properties.put("cautions", Property.of(property -> property.text(value -> value)));
                properties.put("summary", Property.of(property -> property.text(value -> value)));
                properties.put("className", Property.of(property -> property.keyword(value -> value)));
                properties.put("methodName", Property.of(property -> property.keyword(value -> value)));
                properties.put("codeChunk", Property.of(property -> property.text(value -> value)));
                properties.put("searchText", Property.of(property -> property.text(value -> value)));
                properties.put("updatedAt", Property.of(property -> property.date(value -> value)));
                elasticsearchClient.indices().create(request -> request.index(assetIndex).mappings(mapping -> mapping.properties(properties)));
            }
        } catch (IOException | ElasticsearchException exception) {
            throw new IllegalStateException("Elasticsearch index init failed: check app.elasticsearch.uris and docker-compose ES service", exception);
        }
    }

    private void writeDocument(String id, Map<String, Object> document) {
        try {
            elasticsearchClient.index(request -> request.index(assetIndex).id(id).document(document));
        } catch (IOException | ElasticsearchException exception) {
            throw new IllegalStateException("Elasticsearch document write failed", exception);
        }
    }

    private String buildSearchText(CodeAsset asset, ParsedCodeChunk chunk, AssetSummaryResult summaryResult) {
        return asset.getAssetName() + "\n"
                + asset.getLanguage() + "\n"
                + asset.getDepartment() + "\n"
                + String.valueOf(asset.getFramework()) + "\n"
                + String.join(",", summaryResult.getTags()) + "\n"
                + summaryResult.getSummary() + "\n"
                + chunk.getClassName() + "\n"
                + chunk.getMethodName() + "\n"
                + chunk.getCodeChunk();
    }
}
