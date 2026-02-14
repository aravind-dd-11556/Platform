package com.platform.service.infrastructure.cache;

import com.platform.common.context.TenantContext;
import com.platform.model.entity.infrastructure.InfrastructureLayer;
import com.platform.model.entity.infrastructure.ProviderType;
import com.platform.model.entity.infrastructure.TenantInfrastructureConfig;
import com.platform.security.ratelimit.RateLimitProvider;
import com.platform.service.infrastructure.InfrastructureConfigService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Factory for creating and caching CacheService instances
 * Selects appropriate provider (Redis, Caffeine, ElastiCache) based on tenant configuration
 *
 * Key Features:
 * - Per-tenant provider selection
 * - Instance caching (60 min TTL)
 * - Automatic credential decryption
 * - Runtime provider switching
 */
@Component
@Slf4j
public class CacheServiceFactory {

    private final InfrastructureConfigService configService;
    private final CacheService defaultCacheService; // Fallback

    // Cache of CacheService instances per tenant
    private final Map<Long, CachedCacheService> cache = new ConcurrentHashMap<>();

    // Cache TTL (60 minutes)
    private static final long CACHE_TTL_MS = 60 * 60 * 1000;

    public CacheServiceFactory(InfrastructureConfigService configService,
                                @Nullable CacheService defaultCacheService) {
        this.configService = configService;
        // Use provided default or fall back to in-memory Caffeine
        this.defaultCacheService = defaultCacheService != null
                ? defaultCacheService
                : new CaffeineCacheService(Map.of());
    }

    /**
     * Get cache service for current tenant (from TenantContext)
     */
    public CacheService getCacheService() {
        Long tenantId = TenantContext.getTenantId();
        return getCacheService(tenantId);
    }

    /**
     * Get cache service for specific tenant
     * Uses caching to avoid repeated client initialization
     */
    public CacheService getCacheService(Long tenantId) {
        // Check cache first
        CachedCacheService cached = cache.get(tenantId);
        if (cached != null && !cached.isExpired()) {
            log.debug("Using cached cache service for tenant {}: provider={}",
                tenantId, cached.getService().getProviderType());
            return cached.getService();
        }

        // Cache miss or expired - create new instance
        CacheService service = createCacheService(tenantId);

        // Update cache
        cache.put(tenantId, new CachedCacheService(service, System.currentTimeMillis() + CACHE_TTL_MS));

        log.info("Created and cached cache service for tenant {}: provider={}",
            tenantId, service.getProviderType());

        return service;
    }

    /**
     * Get rate limit provider for current tenant
     */
    public RateLimitProvider getRateLimitProvider() {
        Long tenantId = TenantContext.getTenantId();
        return getRateLimitProvider(tenantId);
    }

    /**
     * Get rate limit provider for specific tenant
     */
    public RateLimitProvider getRateLimitProvider(Long tenantId) {
        CacheService cacheService = getCacheService(tenantId);

        // All cache service implementations should also implement RateLimitProvider
        if (cacheService instanceof RateLimitProvider rateLimitProvider) {
            return rateLimitProvider;
        }

        throw new IllegalStateException(
            "Cache service does not implement RateLimitProvider: " + cacheService.getClass());
    }

    /**
     * Invalidate cache for a tenant (called when configuration changes)
     */
    public void invalidateCache(Long tenantId) {
        cache.remove(tenantId);
        log.info("Invalidated cache service cache for tenant {}", tenantId);
    }

    /**
     * Invalidate entire cache (called on application startup or admin command)
     */
    public void invalidateAll() {
        cache.clear();
        log.info("Invalidated all cache service caches");
    }

    /**
     * Create cache service instance based on tenant configuration
     */
    private CacheService createCacheService(Long tenantId) {
        try {
            // Get default caching configuration for tenant
            TenantInfrastructureConfig config = configService.getDefaultConfig(
                tenantId,
                InfrastructureLayer.CACHING
            );

            ProviderType provider = config.getProviderType();
            Map<String, Object> providerConfig = config.getProviderConfig();

            log.debug("Creating cache service for tenant {}: provider={}", tenantId, provider);

            // Create appropriate service based on provider type
            // TODO: Implement RedisCacheService, CaffeineCacheService, ElastiCacheService
            return switch (provider) {
                case AWS -> {
                    // ElastiCache uses Redis protocol, so same implementation as Redis
                    log.info("Using Redis-compatible service for AWS ElastiCache");
                    yield new RedisCacheService(providerConfig);
                }
                case GCP -> {
                    // Memorystore uses Redis protocol
                    log.info("Using Redis-compatible service for GCP Memorystore");
                    yield new RedisCacheService(providerConfig);
                }
                case AZURE -> {
                    // Azure Cache uses Redis protocol
                    log.info("Using Redis-compatible service for Azure Cache");
                    yield new RedisCacheService(providerConfig);
                }
                case ON_PREMISE -> {
                    // Check if Redis or in-memory Caffeine
                    String cacheType = (String) providerConfig.getOrDefault("type", "redis");
                    if ("redis".equalsIgnoreCase(cacheType)) {
                        yield new RedisCacheService(providerConfig);
                    } else {
                        yield new CaffeineCacheService(providerConfig);
                    }
                }
            };

        } catch (Exception e) {
            log.error("Failed to create cache service for tenant {}, falling back to default", tenantId, e);
            // Fallback to default cache service on error
            return defaultCacheService;
        }
    }

    /**
     * Cached cache service with expiration time
     */
    private static class CachedCacheService {
        private final CacheService service;
        private final long expiresAt;

        public CachedCacheService(CacheService service, long expiresAt) {
            this.service = service;
            this.expiresAt = expiresAt;
        }

        public CacheService getService() {
            return service;
        }

        public boolean isExpired() {
            return System.currentTimeMillis() > expiresAt;
        }
    }
}
