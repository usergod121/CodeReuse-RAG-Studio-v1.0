package com.example.aicodehubbackend.dashboard.service.impl;

import com.example.aicodehubbackend.common.redis.RedisBehaviorService;
import com.example.aicodehubbackend.dashboard.mapper.DashboardMapper;
import com.example.aicodehubbackend.dashboard.model.vo.DashboardFeedbackItemVO;
import com.example.aicodehubbackend.dashboard.model.vo.DashboardHotAssetVO;
import com.example.aicodehubbackend.dashboard.model.vo.DashboardMetricVO;
import com.example.aicodehubbackend.dashboard.model.vo.DashboardOverviewVO;
import com.example.aicodehubbackend.dashboard.model.vo.DashboardTrendPointVO;
import com.example.aicodehubbackend.dashboard.service.DashboardService;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class DashboardServiceImpl implements DashboardService {

    private static final int HOT_LIMIT = 4;
    private static final int FEEDBACK_LIMIT = 3;

    private final DashboardMapper dashboardMapper;
    private final RedisBehaviorService redisBehaviorService;

    public DashboardServiceImpl(DashboardMapper dashboardMapper, RedisBehaviorService redisBehaviorService) {
        this.dashboardMapper = dashboardMapper;
        this.redisBehaviorService = redisBehaviorService;
    }

    @Override
    public DashboardOverviewVO getOverview(String range) {
        int days = parseRangeDays(range);
        String normalizedRange = normalizeRange(range);
        DashboardOverviewVO cached = redisBehaviorService.getDashboardOverview(normalizedRange, DashboardOverviewVO.class);
        if (cached != null) {
            return cached;
        }
        DashboardOverviewVO overview = new DashboardOverviewVO();
        overview.setMetrics(buildMetrics());
        overview.setTrendData(buildTrendData(days));
        overview.setHotAssets(defaultList(dashboardMapper.selectHotAssets(HOT_LIMIT)));
        overview.setHotQueries(defaultList(redisBehaviorService.topHotQueries(8)));
        overview.setActiveRange(normalizedRange);
        redisBehaviorService.cacheDashboardOverview(normalizedRange, overview);
        return overview;
    }

    private List<DashboardMetricVO> buildMetrics() {
        List<DashboardMetricVO> metrics = new ArrayList<>();
        metrics.add(new DashboardMetricVO("沉淀资产", String.valueOf(defaultLong(dashboardMapper.countOnlineAssets())), "当前在线可复用代码资产总数"));
        metrics.add(new DashboardMetricVO("累计复用", String.valueOf(defaultLong(dashboardMapper.sumReuseCount())), "来自用户显式标记复用的累计次数"));
        metrics.add(new DashboardMetricVO("累计点赞", String.valueOf(defaultLong(dashboardMapper.sumLikeCount())), "团队成员对代码资产的正向反馈次数"));
        return metrics;
    }

    private List<DashboardTrendPointVO> buildTrendData(int days) {
        Map<LocalDate, DashboardTrendPointVO> trendMap = new LinkedHashMap<>();
        LocalDate today = LocalDate.now();
        for (int i = days - 1; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            trendMap.put(date, new DashboardTrendPointVO(label(date), 0L, 0L));
        }

        for (DashboardTrendPointVO item : defaultList(dashboardMapper.selectUploadTrend(days))) {
            LocalDate date = parseDate(item.getName());
            DashboardTrendPointVO existing = trendMap.get(date);
            if (existing != null) {
                existing.setUpload(defaultLong(item.getUpload()));
            }
        }
        for (DashboardTrendPointVO item : safeReuseTrend(days)) {
            LocalDate date = parseDate(item.getName());
            DashboardTrendPointVO existing = trendMap.get(date);
            if (existing != null) {
                existing.setReuse(defaultLong(item.getReuse()));
            }
        }
        return new ArrayList<>(trendMap.values());
    }

    private List<DashboardTrendPointVO> safeReuseTrend(int days) {
        try {
            return defaultList(dashboardMapper.selectReuseTrend(days));
        } catch (DataAccessException exception) {
            return Collections.emptyList();
        }
    }

    private int parseRangeDays(String range) {
        if ("30d".equalsIgnoreCase(range)) {
            return 30;
        }
        if ("90d".equalsIgnoreCase(range)) {
            return 90;
        }
        return 7;
    }

    private String normalizeRange(String range) {
        if ("30d".equalsIgnoreCase(range)) {
            return "30d";
        }
        if ("90d".equalsIgnoreCase(range)) {
            return "90d";
        }
        return "7d";
    }

    private String label(LocalDate date) {
        return date.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.CHINESE);
    }

    private LocalDate parseDate(String value) {
        return LocalDate.parse(value);
    }

    private Long defaultLong(Long value) {
        return value == null ? 0L : value;
    }

    private <T> List<T> defaultList(List<T> list) {
        return list == null ? Collections.emptyList() : list;
    }
}
