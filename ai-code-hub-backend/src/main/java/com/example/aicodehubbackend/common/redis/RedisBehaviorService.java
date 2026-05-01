package com.example.aicodehubbackend.common.redis;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Service
public class RedisBehaviorService {

    private final RedisTemplate<String, Object> redisTemplate;
    private final StringRedisTemplate stringRedisTemplate;

    public RedisBehaviorService(RedisTemplate<String, Object> redisTemplate, StringRedisTemplate stringRedisTemplate) {
        this.redisTemplate = redisTemplate;
        this.stringRedisTemplate = stringRedisTemplate;
    }

    public void recordHotQuery(String query) {
        stringRedisTemplate.opsForZSet().incrementScore(RedisKeys.SEARCH_HOT, query, 1D);
    }

    public List<String> topHotQueries(int limit) {
        Set<String> values = stringRedisTemplate.opsForZSet().reverseRange(RedisKeys.SEARCH_HOT, 0, Math.max(0, limit - 1));
        if (values == null || values.isEmpty()) {
            return Collections.emptyList();
        }
        return values.stream().collect(Collectors.toList());
    }

    public boolean isLiked(Long assetId, Long userId) {
        Boolean member = stringRedisTemplate.opsForSet().isMember(RedisKeys.assetLikeUserKey(assetId), String.valueOf(userId));
        return Boolean.TRUE.equals(member);
    }

    public boolean isReused(Long assetId, Long userId) {
        Boolean member = stringRedisTemplate.opsForSet().isMember(RedisKeys.assetReuseUserKey(assetId), String.valueOf(userId));
        return Boolean.TRUE.equals(member);
    }

    public void setLiked(Long assetId, Long userId, boolean liked) {
        String key = RedisKeys.assetLikeUserKey(assetId);
        if (liked) {
            stringRedisTemplate.opsForSet().add(key, String.valueOf(userId));
        } else {
            stringRedisTemplate.opsForSet().remove(key, String.valueOf(userId));
        }
        stringRedisTemplate.expire(key, Duration.ofDays(30));
    }

    public void setReused(Long assetId, Long userId, boolean reused) {
        String key = RedisKeys.assetReuseUserKey(assetId);
        if (reused) {
            stringRedisTemplate.opsForSet().add(key, String.valueOf(userId));
        } else {
            stringRedisTemplate.opsForSet().remove(key, String.valueOf(userId));
        }
        stringRedisTemplate.expire(key, Duration.ofDays(30));
    }

    public void increaseLikeCount(Long assetId, long delta) {
        stringRedisTemplate.opsForHash().increment(RedisKeys.ASSET_LIKE_COUNT, String.valueOf(assetId), delta);
    }

    public void increaseReuseCount(Long assetId, long delta) {
        stringRedisTemplate.opsForHash().increment(RedisKeys.ASSET_REUSE_COUNT, String.valueOf(assetId), delta);
    }

    public Long getLikeCount(Long assetId) {
        Object value = stringRedisTemplate.opsForHash().get(RedisKeys.ASSET_LIKE_COUNT, String.valueOf(assetId));
        return value == null ? null : Long.valueOf(String.valueOf(value));
    }

    public Long getReuseCount(Long assetId) {
        Object value = stringRedisTemplate.opsForHash().get(RedisKeys.ASSET_REUSE_COUNT, String.valueOf(assetId));
        return value == null ? null : Long.valueOf(String.valueOf(value));
    }

    public <T> T getDashboardOverview(String range, Class<T> type) {
        Object value = redisTemplate.opsForValue().get(RedisKeys.dashboardOverviewKey(range));
        return type.isInstance(value) ? type.cast(value) : null;
    }

    public void cacheDashboardOverview(String range, Object overview) {
        long ttlSeconds;
        if ("30d".equalsIgnoreCase(range)) {
            ttlSeconds = 120 + ThreadLocalRandom.current().nextInt(61);
        } else if ("90d".equalsIgnoreCase(range)) {
            ttlSeconds = 180 + ThreadLocalRandom.current().nextInt(121);
        } else {
            ttlSeconds = 60 + ThreadLocalRandom.current().nextInt(31);
        }
        redisTemplate.opsForValue().set(RedisKeys.dashboardOverviewKey(range), overview, Duration.ofSeconds(ttlSeconds));
    }

    public void evictDashboardOverview() {
        redisTemplate.delete(List.of(
                RedisKeys.dashboardOverviewKey("7d"),
                RedisKeys.dashboardOverviewKey("30d"),
                RedisKeys.dashboardOverviewKey("90d")
        ));
    }
}
