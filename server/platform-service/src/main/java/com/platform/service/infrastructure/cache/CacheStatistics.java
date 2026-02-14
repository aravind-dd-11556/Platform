package com.platform.service.infrastructure.cache;

import lombok.Builder;
import lombok.Data;

/**
 * Cache statistics data
 * Contains metrics about cache performance and usage
 */
@Data
@Builder
public class CacheStatistics {

    /**
     * Total number of cache hits
     */
    private long hits;

    /**
     * Total number of cache misses
     */
    private long misses;

    /**
     * Number of entries currently in the cache
     */
    private long size;

    /**
     * Cache hit ratio (hits / (hits + misses))
     */
    private double hitRatio;

    /**
     * Memory used by the cache (bytes), if available
     */
    private Long memoryUsedBytes;

    /**
     * Provider-specific additional information
     */
    private String providerInfo;

    /**
     * Calculate hit ratio from hits and misses
     */
    public static CacheStatisticsBuilder builderWithRatio() {
        return new CacheStatisticsBuilder() {
            @Override
            public CacheStatistics build() {
                CacheStatistics stats = super.build();
                long total = stats.hits + stats.misses;
                stats.hitRatio = total > 0 ? (double) stats.hits / total : 0.0;
                return stats;
            }
        };
    }
}
