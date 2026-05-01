package com.example.aicodehubbackend.common.redis;

public final class RedisKeys {

    public static final String SEARCH_HOT = "search:hot";
    public static final String ASSET_LIKE_COUNT = "asset:like:count";
    public static final String ASSET_REUSE_COUNT = "asset:reuse:count";
    public static final String DASHBOARD_OVERVIEW_PREFIX = "dashboard:overview:";

    private RedisKeys() {
    }

    public static String assetLikeUserKey(Long assetId) {
        return "asset:like:user:" + assetId;
    }

    public static String assetReuseUserKey(Long assetId) {
        return "asset:reuse:user:" + assetId;
    }

    public static String dashboardOverviewKey(String range) {
        return DASHBOARD_OVERVIEW_PREFIX + range;
    }
}
