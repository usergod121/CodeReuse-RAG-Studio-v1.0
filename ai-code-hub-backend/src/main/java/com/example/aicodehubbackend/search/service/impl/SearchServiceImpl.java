package com.example.aicodehubbackend.search.service.impl;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.ElasticsearchException;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import com.example.aicodehubbackend.asset.model.vo.CodeStructureNodeVO;
import com.example.aicodehubbackend.common.exception.BusinessException;
import com.example.aicodehubbackend.common.result.ResultCode;
import com.example.aicodehubbackend.common.util.UserContext;
import com.example.aicodehubbackend.common.redis.RedisBehaviorService;
import com.example.aicodehubbackend.search.mapper.SearchMapper;
import com.example.aicodehubbackend.search.model.dto.SearchClickRequest;
import com.example.aicodehubbackend.search.model.dto.SearchHybridRequest;
import com.example.aicodehubbackend.search.model.vo.SearchAssetRow;
import com.example.aicodehubbackend.search.model.vo.SearchHistoryItemVO;
import com.example.aicodehubbackend.search.model.vo.SearchHybridResponse;
import com.example.aicodehubbackend.search.model.vo.SearchResultVO;
import com.example.aicodehubbackend.search.model.vo.SearchVectorRow;
import com.example.aicodehubbackend.search.service.SearchService;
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
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class SearchServiceImpl implements SearchService {

    private static final Logger log = LoggerFactory.getLogger(SearchServiceImpl.class);
    private static final int DEFAULT_PAGE_NUM = 1;
    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 50;

    private final ElasticsearchClient elasticsearchClient;
    private final SearchMapper searchMapper;
    private final RedisBehaviorService redisBehaviorService;
    private final JdbcTemplate vectorJdbcTemplate;
    private final OpenAiEmbeddingModel assetEmbeddingModel;
    private final String assetIndex;
    private final int embeddingDimensions;

    public SearchServiceImpl(ElasticsearchClient elasticsearchClient,
                             SearchMapper searchMapper,
                             RedisBehaviorService redisBehaviorService,
                             @Qualifier("vectorJdbcTemplate") JdbcTemplate vectorJdbcTemplate,
                             ObjectProvider<OpenAiEmbeddingModel> assetEmbeddingModelProvider,
                             @Value("${app.elasticsearch.asset-index}") String assetIndex,
                             @Value("${app.langchain.embedding-dimensions:1536}") int embeddingDimensions) {
        this.elasticsearchClient = elasticsearchClient;
        this.searchMapper = searchMapper;
        this.redisBehaviorService = redisBehaviorService;
        this.vectorJdbcTemplate = vectorJdbcTemplate;
        this.assetEmbeddingModel = assetEmbeddingModelProvider.getIfAvailable();
        this.assetIndex = assetIndex;
        this.embeddingDimensions = embeddingDimensions;
    }

    @Override
    @Transactional
    public SearchHybridResponse hybridSearch(SearchHybridRequest request) {
        Long userId = currentUserId();
        String query = normalizeQuery(request);
        int pageNum = normalizePageNum(request.getPageNum());
        int pageSize = normalizePageSize(request.getPageSize());
        String searchId = generateSearchId();

        searchMapper.upsertQueryStat(query, trimToEmpty(request.getDepartment()));
        redisBehaviorService.recordHotQuery(query);
        searchMapper.insertSearchHistory(userId, query);

        int fetchSize = pageNum * pageSize;
        SearchResponse<Map> response = searchEs(request, query, fetchSize);
        List<Hit<Map>> hits = response.hits().hits();
        List<SearchVectorRow> vectorRows = searchVector(request, query, fetchSize * 2);
        List<Long> assetIds = mergeAssetIds(hits, vectorRows);
        Map<Long, SearchAssetRow> assetMap = loadAssetMap(assetIds);

        LinkedHashMap<Long, SearchResultVO> resultMap = new LinkedHashMap<>();
        int rank = 0;
        for (Hit<Map> hit : hits) {
            Long assetId = assetIdFromHit(hit);
            SearchAssetRow asset = assetId == null ? null : assetMap.get(assetId);
            if (asset == null || !matchesDepartment(asset, request.getDepartment()) || resultMap.containsKey(assetId)) {
                continue;
            }
            rank++;
            SearchResultVO result = toResult(hit, asset, rank);
            resultMap.put(assetId, result);
        }

        for (SearchVectorRow row : vectorRows) {
            Long assetId = row.getAssetId();
            SearchAssetRow asset = assetId == null ? null : assetMap.get(assetId);
            if (asset == null || !matchesDepartment(asset, request.getDepartment())) {
                continue;
            }
            SearchResultVO existing = resultMap.get(assetId);
            if (existing == null) {
                rank++;
                resultMap.put(assetId, toVectorResult(row, asset, buildAssetResultId(assetId, rank)));
            } else {
                existing.getMatchReason().add(0, vectorMatchReason(row.getSimilarity()));
                existing.setTrust(Math.max(existing.getTrust(), toVectorTrust(row.getSimilarity())));
            }
        }

        List<SearchResultVO> results = new ArrayList<>(resultMap.values());
        results.sort((left, right) -> Integer.compare(right.getTrust(), left.getTrust()));
        int from = Math.min((pageNum - 1) * pageSize, results.size());
        int to = Math.min(from + pageSize, results.size());
        List<SearchResultVO> pageResults = results.subList(from, to);

        SearchHybridResponse payload = new SearchHybridResponse();
        payload.setSearchId(searchId);
        payload.setList(pageResults);
        payload.setTotal((long) results.size());
        payload.setPageNum(pageNum);
        payload.setPageSize(pageSize);
        return payload;
    }

    @Override
    @Transactional
    public void recordClick(SearchClickRequest request) {
        Long userId = currentUserId();
        if (request == null || request.getAssetId() == null || !StringUtils.hasText(request.getQuery())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "query and assetId are required");
        }
        int rankNo = request.getRankNo() == null || request.getRankNo() <= 0 ? 1 : request.getRankNo();
        searchMapper.insertSearchClick(userId, request.getQuery().trim(), request.getAssetId(), rankNo);
    }

    @Override
    public List<SearchHistoryItemVO> listHistory(Integer limit) {
        int safeLimit = limit == null || limit <= 0 ? 8 : Math.min(limit, 20);
        return searchMapper.selectSearchHistory(currentUserId(), safeLimit);
    }

    private SearchResponse<Map> searchEs(SearchHybridRequest request, String query, int size) {
        try {
            return elasticsearchClient.search(search -> search
                    .index(assetIndex)
                    .from(0)
                    .size(size)
                    .query(esQuery -> esQuery.bool(bool -> {
                        bool.must(must -> must.multiMatch(multi -> multi
                                .query(query)
                                .fields("searchText^3", "assetName^2", "summary^2", "codeChunk", "className^2", "methodName^2", "tags")));
                        if (StringUtils.hasText(request.getLanguage())) {
                            bool.filter(filter -> filter.term(term -> term.field("language").value(request.getLanguage().trim())));
                        }
                        if (StringUtils.hasText(request.getDepartment())) {
                            bool.filter(filter -> filter.term(term -> term.field("department").value(request.getDepartment().trim())));
                        }
                        if (!CollectionUtils.isEmpty(request.getTags())) {
                            for (String tag : request.getTags()) {
                                if (StringUtils.hasText(tag)) {
                                    bool.filter(filter -> filter.term(term -> term.field("tags").value(tag.trim())));
                                }
                            }
                        }
                        return bool;
                    })), Map.class);
        } catch (IOException | ElasticsearchException exception) {
            throw new BusinessException(ResultCode.INTERNAL_SERVER_ERROR, "Elasticsearch search failed: check ES service, index, and module 2 indexing state");
        }
    }

    private List<SearchVectorRow> searchVector(SearchHybridRequest request, String query, int limit) {
        if (assetEmbeddingModel == null) {
            log.warn("Vector search skipped because embedding provider is disabled or unavailable.");
            return Collections.emptyList();
        }
        String queryEmbedding = generateQueryEmbedding(query);
        if (queryEmbedding == null) {
            return Collections.emptyList();
        }
        Integer embeddingCount = vectorJdbcTemplate.queryForObject("SELECT COUNT(*) FROM code_asset_embedding WHERE embedding IS NOT NULL", Integer.class);
        if (embeddingCount == null || embeddingCount == 0) {
            log.warn("Vector search skipped because pgvector has no embedding rows. Re-upload assets or rebuild embeddings.");
            return Collections.emptyList();
        }
        List<Object> params = new ArrayList<>();
        params.add(queryEmbedding);
        StringBuilder sql = new StringBuilder("SELECT asset_id, chunk_id, class_name, method_name, chunk_content, 1 - (embedding <=> ?::vector) AS similarity FROM code_asset_embedding WHERE embedding IS NOT NULL");
        if (StringUtils.hasText(request.getLanguage())) {
            sql.append(" AND language = ?");
            params.add(request.getLanguage().trim());
        }
        sql.append(" ORDER BY embedding <=> ?::vector LIMIT ?");
        params.add(queryEmbedding);
        params.add(limit);
        return vectorJdbcTemplate.query(sql.toString(), params.toArray(), (rs, rowNum) -> {
            SearchVectorRow row = new SearchVectorRow();
            row.setAssetId(rs.getLong("asset_id"));
            row.setChunkId(rs.getString("chunk_id"));
            row.setClassName(rs.getString("class_name"));
            row.setMethodName(rs.getString("method_name"));
            row.setChunkContent(rs.getString("chunk_content"));
            row.setSimilarity(rs.getDouble("similarity"));
            return row;
        });
    }

    private String generateQueryEmbedding(String query) {
        try {
            Response<Embedding> response = assetEmbeddingModel.embed(query);
            List<Float> vector = response.content().vectorAsList();
            if (vector.size() != embeddingDimensions) {
                log.error("Query embedding dimension mismatch. expected={}, actual={}", embeddingDimensions, vector.size());
                return null;
            }
            return vector.toString();
        } catch (Exception exception) {
            log.error("Query embedding generation failed. query={}", query, exception);
            return null;
        }
    }

    private List<Long> mergeAssetIds(List<Hit<Map>> hits, List<SearchVectorRow> vectorRows) {
        Set<Long> assetIds = new LinkedHashSet<>();
        for (Hit<Map> hit : hits) {
            Long assetId = assetIdFromHit(hit);
            if (assetId != null) {
                assetIds.add(assetId);
            }
        }
        for (SearchVectorRow row : vectorRows) {
            if (row.getAssetId() != null) {
                assetIds.add(row.getAssetId());
            }
        }
        return new ArrayList<>(assetIds);
    }

    private Map<Long, SearchAssetRow> loadAssetMap(List<Long> assetIds) {
        if (CollectionUtils.isEmpty(assetIds)) {
            return Collections.emptyMap();
        }
        Map<Long, SearchAssetRow> map = new HashMap<>();
        for (SearchAssetRow row : searchMapper.selectAssetsByIds(assetIds)) {
            map.put(row.getAssetId(), row);
        }
        return map;
    }

    private SearchResultVO toResult(Hit<Map> hit, SearchAssetRow asset, int rankNo) {
        Map source = hit.source() == null ? Collections.emptyMap() : hit.source();
        SearchResultVO result = new SearchResultVO();
        result.setId(buildAssetResultId(asset.getAssetId(), rankNo));
        result.setAssetId(asset.getAssetId());
        result.setTitle(asset.getAssetName());
        result.setLanguage(asset.getLanguage());
        result.setDepartment(asset.getDepartment());
        result.setTrust(toTrust(hit.score()));
        result.setReuseCount(asset.getReuseCount() == null ? 0L : asset.getReuseCount());
        result.setMatchReason(buildMatchReasons(source, rankNo));
        result.setSummary(asset.getSummary());
        result.setCode(valueOrFallback(valueAsString(source.get("codeChunk")), asset.getCodeContent()));
        result.setTree(loadTree(asset.getAssetId()));
        result.setCautions(searchMapper.selectCautionsByAssetId(asset.getAssetId()));
        return result;
    }

    private SearchResultVO toVectorResult(SearchVectorRow row, SearchAssetRow asset, String id) {
        SearchResultVO result = new SearchResultVO();
        result.setId(id);
        result.setAssetId(asset.getAssetId());
        result.setTitle(asset.getAssetName());
        result.setLanguage(asset.getLanguage());
        result.setDepartment(asset.getDepartment());
        result.setTrust(toVectorTrust(row.getSimilarity()));
        result.setReuseCount(asset.getReuseCount() == null ? 0L : asset.getReuseCount());
        result.setMatchReason(buildVectorMatchReasons(row));
        result.setSummary(asset.getSummary());
        result.setCode(valueOrFallback(row.getChunkContent(), asset.getCodeContent()));
        result.setTree(loadTree(asset.getAssetId()));
        result.setCautions(searchMapper.selectCautionsByAssetId(asset.getAssetId()));
        return result;
    }

    private String buildAssetResultId(Long assetId, int rankNo) {
        return assetId + "#asset#" + rankNo;
    }

    private List<String> buildMatchReasons(Map source, int rankNo) {
        List<String> reasons = new ArrayList<>();
        reasons.add("排序：第 " + rankNo + " 位真实检索结果");
        String className = valueAsString(source.get("className"));
        String methodName = valueAsString(source.get("methodName"));
        if (StringUtils.hasText(className)) {
            reasons.add("类名：" + className);
        }
        if (StringUtils.hasText(methodName)) {
            reasons.add("方法：" + methodName);
        }
        Object tags = source.get("tags");
        if (tags instanceof List && !((List<?>) tags).isEmpty()) {
            reasons.add("标签：" + ((List<?>) tags).stream().map(String::valueOf).collect(Collectors.joining("、")));
        }
        return reasons;
    }

    private List<String> buildVectorMatchReasons(SearchVectorRow row) {
        List<String> reasons = new ArrayList<>();
        reasons.add(vectorMatchReason(row.getSimilarity()));
        if (StringUtils.hasText(row.getClassName())) {
            reasons.add("类名：" + row.getClassName());
        }
        if (StringUtils.hasText(row.getMethodName())) {
            reasons.add("方法：" + row.getMethodName());
        }
        return reasons;
    }

    private String vectorMatchReason(Double similarity) {
        return "语义匹配：相似度 " + Math.round(safeSimilarity(similarity) * 100) + "%";
    }

    private Integer toVectorTrust(Double similarity) {
        return Math.max(60, Math.min(98, (int) Math.round(60 + safeSimilarity(similarity) * 38)));
    }

    private double safeSimilarity(Double similarity) {
        if (similarity == null || similarity.isNaN() || similarity.isInfinite()) {
            return 0;
        }
        return Math.max(0, Math.min(1, similarity));
    }

    private boolean matchesDepartment(SearchAssetRow asset, String department) {
        return !StringUtils.hasText(department) || department.trim().equals(asset.getDepartment());
    }

    private List<String> loadTree(Long assetId) {
        List<CodeStructureNodeVO> structures = searchMapper.selectStructuresByAssetId(assetId);
        if (CollectionUtils.isEmpty(structures)) {
            return Collections.emptyList();
        }
        return structures.stream()
                .map(node -> indent(node.getNodeLevel()) + node.getNodePath())
                .collect(Collectors.toList());
    }

    private String indent(Integer level) {
        int safeLevel = level == null || level <= 1 ? 0 : level - 1;
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < safeLevel; i++) {
            builder.append("  ");
        }
        return builder.toString();
    }

    private Long assetIdFromHit(Hit<Map> hit) {
        if (hit.source() == null) {
            return null;
        }
        Object assetId = hit.source().get("assetId");
        if (assetId instanceof Number) {
            return ((Number) assetId).longValue();
        }
        if (assetId instanceof String && StringUtils.hasText((String) assetId)) {
            return Long.valueOf(((String) assetId).trim());
        }
        return null;
    }

    private String normalizeQuery(SearchHybridRequest request) {
        if (request == null || !StringUtils.hasText(request.getQuery())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "query is required");
        }
        return request.getQuery().trim();
    }

    private int normalizePageNum(Integer pageNum) {
        return pageNum == null || pageNum <= 0 ? DEFAULT_PAGE_NUM : pageNum;
    }

    private int normalizePageSize(Integer pageSize) {
        if (pageSize == null || pageSize <= 0) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.min(pageSize, MAX_PAGE_SIZE);
    }

    private Long currentUserId() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        return userId;
    }

    private String trimToEmpty(String value) {
        return StringUtils.hasText(value) ? value.trim() : "";
    }

    private String generateSearchId() {
        return "SEARCH-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private Integer toTrust(Double score) {
        if (score == null) {
            return 70;
        }
        return Math.max(60, Math.min(99, (int) Math.round(70 + score * 8)));
    }

    private String valueAsString(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private String valueOrFallback(String value, String fallback) {
        return StringUtils.hasText(value) ? value : fallback;
    }
}
