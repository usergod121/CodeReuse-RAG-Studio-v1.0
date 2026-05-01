package com.example.aicodehubbackend.workbench.service.serviceImpl;

import com.example.aicodehubbackend.common.exception.BusinessException;
import com.example.aicodehubbackend.common.result.ResultCode;
import com.example.aicodehubbackend.common.util.UserContext;
import com.example.aicodehubbackend.common.redis.RedisBehaviorService;
import com.example.aicodehubbackend.user.entity.SysUser;
import com.example.aicodehubbackend.user.mapper.SysUserMapper;
import com.example.aicodehubbackend.workbench.constant.WorkBenchConstants;
import com.example.aicodehubbackend.workbench.mapper.WorkBenchMapper;
import com.example.aicodehubbackend.workbench.model.dto.WorkBenchRecentAssetQueryRequest;
import com.example.aicodehubbackend.workbench.model.dto.WorkBenchTaskQueryRequest;
import com.example.aicodehubbackend.workbench.model.vo.AssetTagRow;
import com.example.aicodehubbackend.workbench.model.vo.PageVO;
import com.example.aicodehubbackend.workbench.model.vo.WorkBenchActionVO;
import com.example.aicodehubbackend.workbench.model.vo.WorkBenchAssetVO;
import com.example.aicodehubbackend.workbench.model.vo.WorkBenchHotAssetVO;
import com.example.aicodehubbackend.workbench.model.vo.WorkBenchMetricsVO;
import com.example.aicodehubbackend.workbench.model.vo.WorkBenchRecommendationsVO;
import com.example.aicodehubbackend.workbench.model.vo.WorkBenchTaskVO;
import com.example.aicodehubbackend.workbench.model.vo.WorkBenchUserVO;
import com.example.aicodehubbackend.workbench.model.vo.WorkbenchOverviewResponse;
import com.example.aicodehubbackend.workbench.service.WorkBenchService;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class WorkBenchServiceImpl implements WorkBenchService {

    private final WorkBenchMapper workBenchMapper;
    private final SysUserMapper sysUserMapper;
    private final RedisBehaviorService redisBehaviorService;

    public WorkBenchServiceImpl(WorkBenchMapper workBenchMapper, SysUserMapper sysUserMapper, RedisBehaviorService redisBehaviorService) {
        this.workBenchMapper = workBenchMapper;
        this.sysUserMapper = sysUserMapper;
        this.redisBehaviorService = redisBehaviorService;
    }

    @Override
    public WorkbenchOverviewResponse getOverview() {
        Long userId = currentUserId();

        WorkbenchOverviewResponse response = new WorkbenchOverviewResponse();
        response.setUser(buildUser(userId));
        response.setQuickActions(buildQuickActions());
        response.setMetrics(getMetrics());
        response.setRecentTasks(workBenchMapper.selectRecentTasksByUserId(userId, WorkBenchConstants.RECENT_TASK_LIMIT));
        response.setRecentAssets(fillAssetTags(workBenchMapper.selectRecentAssets(userId, WorkBenchConstants.ASSET_TYPE_ALL, WorkBenchConstants.RECENT_ASSET_LIMIT)));
        response.setRecommendations(getRecommendations());
        return response;
    }

    @Override
    public PageVO<WorkBenchTaskVO> getTasks(WorkBenchTaskQueryRequest request) {
        Long userId = currentUserId();
        WorkBenchTaskQueryRequest query = request == null ? new WorkBenchTaskQueryRequest() : request;
        int pageNum = normalizePageNum(query.getPageNum());
        int pageSize = normalizePageSize(query.getPageSize());
        int offset = (pageNum - 1) * pageSize;

        PageVO<WorkBenchTaskVO> page = new PageVO<>();
        page.setList(workBenchMapper.selectTasks(userId, trimToNull(query.getStatus()), trimToNull(query.getTaskType()), offset, pageSize));
        page.setTotal(workBenchMapper.countTasks(userId, trimToNull(query.getStatus()), trimToNull(query.getTaskType())));
        page.setPageNum(pageNum);
        page.setPageSize(pageSize);
        return page;
    }

    @Override
    public List<WorkBenchAssetVO> getRecentAssets(WorkBenchRecentAssetQueryRequest request) {
        Long userId = currentUserId();
        WorkBenchRecentAssetQueryRequest query = request == null ? new WorkBenchRecentAssetQueryRequest() : request;
        String type = StringUtils.hasText(query.getType()) ? query.getType().trim().toUpperCase() : WorkBenchConstants.ASSET_TYPE_UPLOADED;
        int limit = query.getLimit() == null || query.getLimit() <= 0 ? WorkBenchConstants.RECENT_ASSET_LIMIT : Math.min(query.getLimit(), WorkBenchConstants.MAX_RECENT_ASSET_LIMIT);
        return fillAssetTags(workBenchMapper.selectRecentAssets(userId, type, limit));
    }

    @Override
    public WorkBenchRecommendationsVO getRecommendations() {
        WorkBenchRecommendationsVO recommendations = new WorkBenchRecommendationsVO();
        List<WorkBenchHotAssetVO> hotAssets = workBenchMapper.selectHotAssets(WorkBenchConstants.HOT_ASSET_LIMIT);
        recommendations.setHotAssets(hotAssets == null ? Collections.emptyList() : hotAssets);
        List<String> hotQueries = redisBehaviorService.topHotQueries(WorkBenchConstants.HOT_QUERY_LIMIT);
        if (CollectionUtils.isEmpty(hotQueries)) {
            hotQueries = workBenchMapper.selectHotQueries(WorkBenchConstants.HOT_QUERY_LIMIT);
        }
        recommendations.setHotQueries(hotQueries == null ? Collections.emptyList() : hotQueries);
        recommendations.setSuggestedActions(Collections.singletonList(new WorkBenchActionVO(WorkBenchConstants.ACTION_UPLOAD, WorkBenchConstants.TITLE_SUGGEST_UPLOAD, WorkBenchConstants.PATH_UPLOAD)));
        return recommendations;
    }

    @Override
    public WorkBenchMetricsVO getMetrics() {
        Long userId = currentUserId();
        WorkBenchMetricsVO metrics = new WorkBenchMetricsVO();
        metrics.setAssetCount(workBenchMapper.countOnlineAssets());
        metrics.setMyUploadCount(workBenchMapper.countAssetsByCreatedBy(userId));
        metrics.setTeamReuseCount(workBenchMapper.sumReuseCount());
        metrics.setRunningTaskCount(workBenchMapper.countRunningTasksByUserId(userId));
        return metrics;
    }

    private WorkBenchUserVO buildUser(Long userId) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "user not found");
        }
        String name = StringUtils.hasText(user.getNickname()) ? user.getNickname() : user.getUsername();
        return new WorkBenchUserVO(user.getId(), name, WorkBenchConstants.DEFAULT_DEPARTMENT);
    }

    private List<WorkBenchActionVO> buildQuickActions() {
        List<WorkBenchActionVO> actions = new ArrayList<>();
        actions.add(new WorkBenchActionVO(WorkBenchConstants.ACTION_UPLOAD, WorkBenchConstants.TITLE_UPLOAD, WorkBenchConstants.PATH_UPLOAD));
        actions.add(new WorkBenchActionVO(WorkBenchConstants.ACTION_SEARCH, WorkBenchConstants.TITLE_SEARCH, WorkBenchConstants.PATH_SEARCH));
        actions.add(new WorkBenchActionVO(WorkBenchConstants.ACTION_ADAPT, WorkBenchConstants.TITLE_ADAPT, WorkBenchConstants.PATH_ADAPT));
        actions.add(new WorkBenchActionVO(WorkBenchConstants.ACTION_DASHBOARD, WorkBenchConstants.TITLE_DASHBOARD, WorkBenchConstants.PATH_DASHBOARD));
        return actions;
    }

    private List<WorkBenchAssetVO> fillAssetTags(List<WorkBenchAssetVO> assets) {
        if (CollectionUtils.isEmpty(assets)) {
            return Collections.emptyList();
        }

        List<Long> assetIds = assets.stream()
                .map(WorkBenchAssetVO::getAssetId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        if (assetIds.isEmpty()) {
            assets.forEach(asset -> asset.setTags(Collections.emptyList()));
            return assets;
        }

        List<AssetTagRow> tagRows = workBenchMapper.selectTagsByAssetIds(assetIds);
        Map<Long, List<String>> tagMap = CollectionUtils.isEmpty(tagRows)
                ? Collections.emptyMap()
                : tagRows.stream().collect(Collectors.groupingBy(AssetTagRow::getAssetId, Collectors.mapping(AssetTagRow::getTagName, Collectors.toList())));
        assets.forEach(asset -> asset.setTags(tagMap.getOrDefault(asset.getAssetId(), Collections.emptyList())));
        return assets;
    }

    private Long currentUserId() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        return userId;
    }

    private int normalizePageNum(Integer pageNum) {
        return pageNum == null || pageNum <= 0 ? WorkBenchConstants.DEFAULT_PAGE_NUM : pageNum;
    }

    private int normalizePageSize(Integer pageSize) {
        if (pageSize == null || pageSize <= 0) {
            return WorkBenchConstants.DEFAULT_PAGE_SIZE;
        }
        return Math.min(pageSize, WorkBenchConstants.MAX_PAGE_SIZE);
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
