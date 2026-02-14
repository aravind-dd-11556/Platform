package com.platform.service.infrastructure.cache;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.stats.CacheStats;
import com.platform.security.ratelimit.RateLimitDecision;
import com.platform.security.ratelimit.RateLimitProvider;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Caffeine (in-memory) implementation of CacheService and RateLimitProvider
 * Used as fallback when Redis is not available or for on-premise deployments without Redis
 *
 * Configuration keys:
 * - maxSize: Maximum number of entries per cache (default: 10000)
 * - defaultTtlMinutes: Default TTL in minutes (default: 60)
 */
@Slf4j
public class CaffeineCacheService implements CacheService, RateLimitProvider {

    private final Map<String, Cache<String, Object>> caches = new ConcurrentHashMap<>();
    private final Map<String, TokenBucket> rateLimitBuckets = new ConcurrentHashMap<>();
    private final int maxSize;
    private final Duration defaultTtl;

    public CaffeineCacheService(Map<String, Object> providerConfig) {
        this.maxSize = (int) providerConfig.getOrDefault("maxSize", 10000);
        int ttlMinutes = (int) providerConfig.getOrDefault("defaultTtlMinutes", 60);
        this.defaultTtl = Duration.ofMinutes(ttlMinutes);
        log.info("Initialized CaffeineCacheService (in-memory) with maxSize={}, defaultTtl={}min", maxSize, ttlMinutes);
    }

    @Override
    public void put(String cacheName, String key, Object value, Duration ttl) {
        try {
            Cache<String, Object> cache = getOrCreateCache(cacheName, ttl);
            cache.put(key, value);
            log.debug("Cache put: {}:{}", cacheName, key);
        } catch (Exception e) {
            log.error("Failed to put cache entry: {}:{}", cacheName, key, e);
            throw new RuntimeException("Cache put failed", e);
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T get(String cacheName, String key, Class<T> type) {
        try {
            Cache<String, Object> cache = getOrCreateCache(cacheName, defaultTtl);
            Object value = cache.getIfPresent(key);
            if (value == null) {
                log.debug("Cache miss: {}:{}", cacheName, key);
                return null;
            }
            log.debug("Cache hit: {}:{}", cacheName, key);
            return (T) value;
        } catch (Exception e) {
            log.error("Failed to get cache entry: {}:{}", cacheName, key, e);
            return null; // Fail-open for cache reads
        }
    }

    @Override
    public void evict(String cacheName, String key) {
        try {
            Cache<String, Object> cache = caches.get(cacheName);
            if (cache != null) {
                cache.invalidate(key);
                log.debug("Cache evict: {}:{}", cacheName, key);
            }
        } catch (Exception e) {
            log.error("Failed to evict cache entry: {}:{}", cacheName, key, e);
        }
    }

    @Override
    public void evictCache(String cacheName) {
        try {
            Cache<String, Object> cache = caches.get(cacheName);
            if (cache != null) {
                long sizeBefore = cache.estimatedSize();
                cache.invalidateAll();
                log.info("Evicted cache {}: ~{} keys deleted", cacheName, sizeBefore);
            }
        } catch (Exception e) {
            log.error("Failed to evict cache: {}", cacheName, e);
        }
    }

    @Override
    public void evictAll() {
        try {
            int cacheCount = caches.size();
            caches.values().forEach(Cache::invalidateAll);
            log.info("Evicted all caches ({} caches cleared)", cacheCount);
        } catch (Exception e) {
            log.error("Failed to evict all caches", e);
        }
    }

    @Override
    public CacheStatistics getStatistics(String cacheName) {
        try {
            Cache<String, Object> cache = caches.get(cacheName);
            if (cache == null) {
                return CacheStatistics.builderWithRatio()
                        .hits(0)
                        .misses(0)
                        .size(0)
                        .providerInfo("IN_MEMORY (Caffeine) - cache not initialized")
                        .build();
            }

            CacheStats stats = cache.stats();
            return CacheStatistics.builderWithRatio()
                    .hits(stats.hitCount())
                    .misses(stats.missCount())
                    .size(cache.estimatedSize())
                    .memoryUsedBytes(null) // Caffeine doesn't provide memory usage
                    .providerInfo("IN_MEMORY (Caffeine)")
                    .build();
        } catch (Exception e) {
            log.error("Failed to get cache statistics for: {}", cacheName, e);
            return CacheStatistics.builderWithRatio()
                    .hits(0)
                    .misses(0)
                    .size(0)
                    .providerInfo("IN_MEMORY (Caffeine) - error: " + e.getMessage())
                    .build();
        }
    }

    @Override
    public String getProviderType() {
        return "IN_MEMORY";
    }

    @Override
    public RateLimitDecision checkLimit(String key, int capacity, double refillRate) {
        try {
            TokenBucket bucket = rateLimitBuckets.computeIfAbsent(key, k -> new TokenBucket(capacity, refillRate));
            return bucket.tryConsume();
        } catch (Exception e) {
            // Fail-open: if check fails, allow the request
            log.warn("Rate limit check failed (allowing request): {}", e.getMessage());
            return RateLimitDecision.allowed(capacity, capacity);
        }
    }

    /**
     * Get or create a Caffeine cache instance for the given cache name
     */
    private Cache<String, Object> getOrCreateCache(String cacheName, Duration ttl) {
        return caches.computeIfAbsent(cacheName, name ->
                Caffeine.newBuilder()
                        .maximumSize(maxSize)
                        .expireAfterWrite(ttl.toMinutes(), TimeUnit.MINUTES)
                        .recordStats() // Enable statistics tracking
                        .build()
        );
    }

    /**
     * In-memory token bucket implementation for rate limiting
     * Thread-safe via synchronized methods
     */
    private static class TokenBucket {
        private final int capacity;
        private final double refillRate; // tokens per second
        private double tokens;
        private long lastRefillTimestamp;

        public TokenBucket(int capacity, double refillRate) {
            this.capacity = capacity;
            this.refillRate = refillRate;
            this.tokens = capacity;
            this.lastRefillTimestamp = System.currentTimeMillis();
        }

        public synchronized RateLimitDecision tryConsume() {
            refill();

            if (tokens >= 1.0) {
                tokens -= 1.0;
                return RateLimitDecision.allowed((int) tokens, capacity);
            } else {
                // Calculate retry-after: time needed to refill 1 token
                long retryAfterMs = (long) ((1.0 - tokens) / refillRate * 1000);
                long retryAfterSeconds = Math.max(1, retryAfterMs / 1000);
                return RateLimitDecision.denied(capacity, retryAfterSeconds);
            }
        }

        private void refill() {
            long now = System.currentTimeMillis();
            long elapsed = now - lastRefillTimestamp;
            double tokensToAdd = (elapsed / 1000.0) * refillRate;
            tokens = Math.min(capacity, tokens + tokensToAdd);
            lastRefillTimestamp = now;
        }
    }
}
