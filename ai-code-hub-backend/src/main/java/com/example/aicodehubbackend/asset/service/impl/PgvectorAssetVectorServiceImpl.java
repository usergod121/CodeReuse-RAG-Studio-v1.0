package com.example.aicodehubbackend.asset.service.impl;

import com.example.aicodehubbackend.asset.model.entity.CodeAsset;
import com.example.aicodehubbackend.asset.model.support.ParsedCodeAsset;
import com.example.aicodehubbackend.asset.model.support.ParsedCodeChunk;
import com.example.aicodehubbackend.asset.service.AssetVectorService;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.model.openai.OpenAiEmbeddingModel;
import dev.langchain4j.model.output.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class PgvectorAssetVectorServiceImpl implements AssetVectorService {

    private static final Logger log = LoggerFactory.getLogger(PgvectorAssetVectorServiceImpl.class);

    private final JdbcTemplate vectorJdbcTemplate;
    private final OpenAiEmbeddingModel assetEmbeddingModel;
    private final int embeddingDimensions;

    public PgvectorAssetVectorServiceImpl(@Qualifier("vectorJdbcTemplate") JdbcTemplate vectorJdbcTemplate,
                                           ObjectProvider<OpenAiEmbeddingModel> assetEmbeddingModelProvider,
                                           @Value("${app.langchain.embedding-dimensions:1536}") int embeddingDimensions) {
        this.vectorJdbcTemplate = vectorJdbcTemplate;
        this.assetEmbeddingModel = assetEmbeddingModelProvider.getIfAvailable();
        this.embeddingDimensions = embeddingDimensions;
    }

    @Override
    public void store(CodeAsset asset, ParsedCodeAsset parsedCodeAsset) {
        ensureTable();
        vectorJdbcTemplate.update("DELETE FROM code_asset_embedding WHERE asset_id = ?", asset.getId());
        for (ParsedCodeChunk chunk : parsedCodeAsset.getChunks()) {
            String embeddingText = buildEmbeddingText(asset, chunk);
            String embeddingLiteral = generateEmbeddingLiteral(asset.getId(), chunk.getChunkId(), embeddingText);
            if (embeddingLiteral == null) {
                vectorJdbcTemplate.update("INSERT INTO code_asset_embedding (asset_id, asset_name, language, summary, chunk_id, class_name, method_name, chunk_content, embedding_text) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                        asset.getId(), asset.getAssetName(), asset.getLanguage(), asset.getSummary(), chunk.getChunkId(), chunk.getClassName(), chunk.getMethodName(), chunk.getCodeChunk(), embeddingText);
            } else {
                vectorJdbcTemplate.update("INSERT INTO code_asset_embedding (asset_id, asset_name, language, summary, chunk_id, class_name, method_name, chunk_content, embedding_text, embedding) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?::vector)",
                        asset.getId(), asset.getAssetName(), asset.getLanguage(), asset.getSummary(), chunk.getChunkId(), chunk.getClassName(), chunk.getMethodName(), chunk.getCodeChunk(), embeddingText, embeddingLiteral);
            }
        }
    }

    private String generateEmbeddingLiteral(Long assetId, String chunkId, String text) {
        if (assetEmbeddingModel == null) {
            log.warn("Embedding provider is disabled or unavailable; storing vector metadata without embedding. assetId={}, chunkId={}", assetId, chunkId);
            return null;
        }
        try {
            Response<Embedding> response = assetEmbeddingModel.embed(text);
            List<Float> vector = response.content().vectorAsList();
            if (vector.size() != embeddingDimensions) {
                log.error("Embedding dimension mismatch. assetId={}, chunkId={}, expected={}, actual={}", assetId, chunkId, embeddingDimensions, vector.size());
                return null;
            }
            return vector.toString();
        } catch (Exception exception) {
            log.error("Embedding generation failed. assetId={}, chunkId={}, text={}", assetId, chunkId, truncate(text), exception);
            return null;
        }
    }

    private String buildEmbeddingText(CodeAsset asset, ParsedCodeChunk chunk) {
        return "资产名：" + asset.getAssetName() + "\n"
                + "语言：" + asset.getLanguage() + "\n"
                + "摘要：" + valueOrEmpty(asset.getSummary()) + "\n"
                + "类名：" + valueOrEmpty(chunk.getClassName()) + "\n"
                + "方法名：" + valueOrEmpty(chunk.getMethodName()) + "\n"
                + "代码：\n" + valueOrEmpty(chunk.getCodeChunk());
    }

    private void ensureTable() {
        vectorJdbcTemplate.execute("CREATE EXTENSION IF NOT EXISTS vector");
        vectorJdbcTemplate.execute("CREATE TABLE IF NOT EXISTS code_asset_embedding (" +
                "id BIGSERIAL PRIMARY KEY," +
                "asset_id BIGINT NOT NULL," +
                "asset_name VARCHAR(128)," +
                "language VARCHAR(32)," +
                "summary TEXT," +
                "chunk_id VARCHAR(128) NOT NULL," +
                "class_name VARCHAR(128)," +
                "method_name VARCHAR(128)," +
                "chunk_content TEXT NOT NULL," +
                "embedding_text TEXT," +
                "embedding vector(" + embeddingDimensions + ")," +
                "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP" +
                ")");
        vectorJdbcTemplate.execute("ALTER TABLE code_asset_embedding ALTER COLUMN embedding TYPE vector(" + embeddingDimensions + ")");
        vectorJdbcTemplate.execute("CREATE INDEX IF NOT EXISTS idx_code_asset_embedding_asset_id ON code_asset_embedding(asset_id)");
        vectorJdbcTemplate.execute("CREATE INDEX IF NOT EXISTS idx_code_asset_embedding_chunk_id ON code_asset_embedding(chunk_id)");
    }

    private String valueOrEmpty(String value) {
        return StringUtils.hasText(value) ? value : "";
    }

    private String truncate(String value) {
        if (value == null) {
            return "";
        }
        return value.length() <= 300 ? value : value.substring(0, 300);
    }
}
