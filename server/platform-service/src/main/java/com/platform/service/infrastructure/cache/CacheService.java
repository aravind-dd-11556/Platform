package com.platform.service.infrastructure.cache;

import java.time.Duration;

/**
 * Abstraction layer for caching operations across different providers
 * (Redis, Caffeine, ElastiCache, Memorystore, Azure Cache)
 *
 * Enables per-tenant cache provider selection and multi-cloud deployments
 */
public interface CacheService {

    /**
     * Store a value in the cache with TTL
     *
     * @param cacheName The cache name (e.g., "FIELDS", "ENTITIES")
     * @param key The cache key
     * @param value The value to cache
     * @param ttl Time-to-live for the cached value
     */
    void put(String cacheName, String key, Object value, Duration ttl);

    /**
     * Retrieve a value from the cache
     *
     * @param cacheName The cache name
     * @param key The cache key
     * @param type The expected type of the cached value
     * @return The cached value, or null if not found
     */
    <T> T get(String cacheName, String key, Class<T> type);

    /**
     * Remove a specific key from the cache
     *
     * @param cacheName The cache name
     * @param key The cache key to evict
     */
    void evict(String cacheName, String key);

    /**
     * Clear all entries in a specific cache
     *
     * @param cacheName The cache name to clear
     */
    void evictCache(String cacheName);

    /**
     * Clear all caches
     */
    void evictAll();

    /**
     * Get statistics for a specific cache
     *
     * @param cacheName The cache name
     * @return Cache statistics (hits, misses, size, etc.)
     */
    CacheStatistics getStatistics(String cacheName);

    /**
     * Get the provider type of this cache service
     *
     * @return Provider type string (e.g., "REDIS", "CAFFEINE", "ELASTICACHE")
     */
    String getProviderType();
}
