package com.platform.service.admin;

import com.platform.dbfirewall.cache.CacheEvictionService;
import com.platform.service.infrastructure.cache.CacheService;
import com.platform.service.infrastructure.cache.CacheServiceFactory;
import com.platform.service.infrastructure.cache.CacheStatistics;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class CacheManagementService {

    private final CacheEvictionService cacheEvictionService;
    private final CacheServiceFactory cacheServiceFactory;

    public Map<String, Object> getCacheStats() {
        Map<String, Object> stats = new LinkedHashMap<>();

        try {
            CacheService cacheService = cacheServiceFactory.getCacheService();
            Collection<String> cacheNames = cacheEvictionService.getCacheNames();
            stats.put("cacheNames", cacheNames);
            stats.put("providerType", cacheService.getProviderType());

            // Per-cache statistics
            Map<String, Map<String, Object>> cacheStats = new LinkedHashMap<>();
            for (String name : cacheNames) {
                try {
                    CacheStatistics cacheStat = cacheService.getStatistics(name);
                    Map<String, Object> statMap = new LinkedHashMap<>();
                    statMap.put("size", cacheStat.getSize());
                    statMap.put("hits", cacheStat.getHits());
                    statMap.put("misses", cacheStat.getMisses());
                    statMap.put("hitRatio", String.format("%.2f%%", cacheStat.getHitRatio() * 100));
                    if (cacheStat.getMemoryUsedBytes() != null) {
                        statMap.put("memoryUsed", formatBytes(cacheStat.getMemoryUsedBytes()));
                    }
                    statMap.put("providerInfo", cacheStat.getProviderInfo());
                    cacheStats.put(name, statMap);
                } catch (Exception e) {
                    log.warn("Failed to get stats for cache {}: {}", name, e.getMessage());
                }
            }
            stats.put("cacheStats", cacheStats);

        } catch (Exception e) {
            log.error("Failed to get cache statistics: {}", e.getMessage());
            stats.put("error", e.getMessage());
        }

        return stats;
    }

    private String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        int exp = (int) (Math.log(bytes) / Math.log(1024));
        String pre = "KMGTPE".charAt(exp - 1) + "";
        return String.format("%.2f %sB", bytes / Math.pow(1024, exp), pre);
    }

    public void evictCache(String cacheName) {
        cacheEvictionService.evictCache(cacheName);
    }

    public void evictAllCaches() {
        cacheEvictionService.evictAllCaches();
    }
}
