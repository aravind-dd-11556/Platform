package com.platform.service.infrastructure.storage;

import com.platform.common.context.TenantContext;
import com.platform.model.entity.infrastructure.InfrastructureLayer;
import com.platform.model.entity.infrastructure.ProviderType;
import com.platform.model.entity.infrastructure.TenantInfrastructureConfig;
import com.platform.service.document.LocalFileStorageService;
import com.platform.service.document.StorageService;
import com.platform.service.infrastructure.InfrastructureConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Factory for creating and caching StorageService instances
 * Selects appropriate provider (AWS S3, GCP GCS, Azure Blob, Local) based on tenant configuration
 *
 * Key Features:
 * - Per-tenant provider selection
 * - Instance caching (60 min TTL)
 * - Automatic credential decryption
 * - Runtime provider switching
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class StorageServiceFactory {

    private final InfrastructureConfigService configService;
    private final LocalFileStorageService localFileStorageService;

    // Cache of StorageService instances per tenant
    // Key: tenantId, Value: StorageService instance
    private final Map<Long, CachedStorageService> cache = new ConcurrentHashMap<>();

    // Cache TTL (60 minutes)
    private static final long CACHE_TTL_MS = 60 * 60 * 1000;

    /**
     * Get storage service for current tenant (from TenantContext)
     */
    public StorageService getStorageService() {
        Long tenantId = TenantContext.getTenantId();
        return getStorageService(tenantId);
    }

    /**
     * Get storage service for specific tenant
     * Uses caching to avoid repeated SDK client initialization
     */
    public StorageService getStorageService(Long tenantId) {
        // Check cache first
        CachedStorageService cached = cache.get(tenantId);
        if (cached != null && !cached.isExpired()) {
            log.debug("Using cached storage service for tenant {}: provider={}",
                tenantId, cached.getService().getProviderType());
            return cached.getService();
        }

        // Cache miss or expired - create new instance
        StorageService service = createStorageService(tenantId);

        // Update cache
        cache.put(tenantId, new CachedStorageService(service, System.currentTimeMillis() + CACHE_TTL_MS));

        log.info("Created and cached storage service for tenant {}: provider={}",
            tenantId, service.getProviderType());

        return service;
    }

    /**
     * Invalidate cache for a tenant (called when configuration changes)
     */
    public void invalidateCache(Long tenantId) {
        cache.remove(tenantId);
        log.info("Invalidated storage service cache for tenant {}", tenantId);
    }

    /**
     * Invalidate entire cache (called on application startup or admin command)
     */
    public void invalidateAll() {
        cache.clear();
        log.info("Invalidated all storage service caches");
    }

    /**
     * Create storage service instance based on tenant configuration
     */
    private StorageService createStorageService(Long tenantId) {
        try {
            // Get default storage configuration for tenant
            TenantInfrastructureConfig config = configService.getDefaultConfig(
                tenantId,
                InfrastructureLayer.STORAGE
            );

            ProviderType provider = config.getProviderType();
            Map<String, Object> providerConfig = config.getProviderConfig();

            log.debug("Creating storage service for tenant {}: provider={}", tenantId, provider);

            // Create appropriate service based on provider type
            return switch (provider) {
                case AWS -> new S3StorageService(providerConfig);
                case GCP -> new GcsStorageService(providerConfig);
                case AZURE -> new AzureBlobStorageService(providerConfig);
                case ON_PREMISE -> localFileStorageService;
            };

        } catch (Exception e) {
            log.error("Failed to create storage service for tenant {}, falling back to local storage", tenantId, e);
            // Fallback to local storage on error
            return localFileStorageService;
        }
    }

    /**
     * Cached storage service with expiration time
     */
    private static class CachedStorageService {
        private final StorageService service;
        private final long expiresAt;

        public CachedStorageService(StorageService service, long expiresAt) {
            this.service = service;
            this.expiresAt = expiresAt;
        }

        public StorageService getService() {
            return service;
        }

        public boolean isExpired() {
            return System.currentTimeMillis() > expiresAt;
        }
    }
}
