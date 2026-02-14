package com.platform.dbfirewall.cache;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Slf4j
public class CacheEvictionService {

    private final CacheManager cacheManager;

    public void evictCache(String cacheName) {
        var cache = cacheManager.getCache(cacheName);
        if (cache != null) {
            cache.clear();
            log.info("Evicted all entries from cache: {}", cacheName);
        }
    }

    public void evictCacheKey(String cacheName, String key) {
        var cache = cacheManager.getCache(cacheName);
        if (cache != null) {
            cache.evict(key);
            log.debug("Evicted key '{}' from cache: {}", key, cacheName);
        }
    }

    public void evictAllCaches() {
        cacheManager.getCacheNames().forEach(name ->
                Objects.requireNonNull(cacheManager.getCache(name)).clear());
        log.info("Evicted all caches");
    }

    public void evictRecordCachesForEntity(Long tenantId, Long entityId) {
        evictCache(CacheNames.SEARCH_RESULTS);
        log.info("Evicted record caches for tenant={}, entity={}", tenantId, entityId);
    }

    public Collection<String> getCacheNames() {
        return cacheManager.getCacheNames();
    }
}
