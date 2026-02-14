package com.platform.service.notification.sms;

import com.platform.common.context.TenantContext;
import com.platform.model.entity.infrastructure.InfrastructureLayer;
import com.platform.model.entity.infrastructure.ProviderType;
import com.platform.model.entity.infrastructure.TenantInfrastructureConfig;
import com.platform.service.infrastructure.InfrastructureConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@RequiredArgsConstructor
@Slf4j
public class SmsServiceFactory {

    private final InfrastructureConfigService configService;

    private final Map<Long, CachedSmsService> cache = new ConcurrentHashMap<>();
    private static final long CACHE_TTL_MS = 60 * 60 * 1000;

    public SmsService getSmsService() {
        Long tenantId = TenantContext.getTenantId();
        return getSmsService(tenantId);
    }

    public SmsService getSmsService(Long tenantId) {
        CachedSmsService cached = cache.get(tenantId);
        if (cached != null && !cached.isExpired()) {
            return cached.service;
        }

        SmsService service = createSmsService(tenantId);
        cache.put(tenantId, new CachedSmsService(service, System.currentTimeMillis() + CACHE_TTL_MS));
        log.info("Created and cached SMS service for tenant {}: provider={}", tenantId, service.getProviderType());
        return service;
    }

    public void invalidateCache(Long tenantId) {
        cache.remove(tenantId);
    }

    private SmsService createSmsService(Long tenantId) {
        try {
            TenantInfrastructureConfig config = configService.getDefaultConfig(tenantId, InfrastructureLayer.SMS);
            ProviderType provider = config.getProviderType();
            Map<String, Object> providerConfig = config.getProviderConfig();

            return switch (provider) {
                case AWS -> new SnsSmsService(providerConfig);
                case GCP, ON_PREMISE -> {
                    String smsProvider = (String) providerConfig.getOrDefault("provider", "log");
                    if ("twilio".equalsIgnoreCase(smsProvider)) {
                        yield new TwilioSmsService(providerConfig);
                    }
                    yield new LogSmsService();
                }
                case AZURE -> new AzureSmsService(providerConfig);
            };
        } catch (Exception e) {
            log.warn("Failed to create SMS service for tenant {}, using log fallback", tenantId, e);
            return new LogSmsService();
        }
    }

    private record CachedSmsService(SmsService service, long expiresAt) {
        boolean isExpired() {
            return System.currentTimeMillis() > expiresAt;
        }
    }
}
