package com.platform.service.notification.email;

import com.platform.common.context.TenantContext;
import com.platform.model.entity.infrastructure.InfrastructureLayer;
import com.platform.model.entity.infrastructure.ProviderType;
import com.platform.model.entity.infrastructure.TenantInfrastructureConfig;
import com.platform.service.infrastructure.InfrastructureConfigService;
import com.platform.service.notification.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@RequiredArgsConstructor
@Slf4j
public class EmailServiceFactory {

    private final InfrastructureConfigService configService;

    private final Map<Long, CachedEmailService> cache = new ConcurrentHashMap<>();
    private static final long CACHE_TTL_MS = 60 * 60 * 1000;

    public NotificationService getEmailService() {
        Long tenantId = TenantContext.getTenantId();
        return getEmailService(tenantId);
    }

    public NotificationService getEmailService(Long tenantId) {
        CachedEmailService cached = cache.get(tenantId);
        if (cached != null && !cached.isExpired()) {
            return cached.service;
        }

        NotificationService service = createEmailService(tenantId);
        cache.put(tenantId, new CachedEmailService(service, System.currentTimeMillis() + CACHE_TTL_MS));
        log.info("Created and cached email service for tenant {}: provider={}", tenantId, service.getProviderType());
        return service;
    }

    public void invalidateCache(Long tenantId) {
        cache.remove(tenantId);
        log.info("Invalidated email service cache for tenant {}", tenantId);
    }

    private NotificationService createEmailService(Long tenantId) {
        try {
            TenantInfrastructureConfig config = configService.getDefaultConfig(tenantId, InfrastructureLayer.EMAIL);
            ProviderType provider = config.getProviderType();
            Map<String, Object> providerConfig = config.getProviderConfig();

            return switch (provider) {
                case AWS -> new SesEmailService(providerConfig);
                case GCP, ON_PREMISE -> new SmtpEmailService(providerConfig);
                case AZURE -> new AzureEmailService(providerConfig);
            };
        } catch (Exception e) {
            log.warn("Failed to create email service for tenant {}, using log fallback", tenantId, e);
            return new LogEmailService();
        }
    }

    private record CachedEmailService(NotificationService service, long expiresAt) {
        boolean isExpired() {
            return System.currentTimeMillis() > expiresAt;
        }
    }
}
