package com.platform.service.infrastructure.messaging;

import com.platform.common.context.TenantContext;
import com.platform.model.entity.infrastructure.InfrastructureLayer;
import com.platform.model.entity.infrastructure.ProviderType;
import com.platform.model.entity.infrastructure.TenantInfrastructureConfig;
import com.platform.service.infrastructure.InfrastructureConfigService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Factory for creating and caching MessagePublisher instances
 * Selects appropriate provider (Kafka, Webhooks, SQS) based on tenant configuration
 *
 * Key Features:
 * - Per-tenant provider selection
 * - Instance caching (60 min TTL)
 * - Automatic credential decryption
 * - Runtime provider switching
 */
@Component
@Slf4j
public class MessagingServiceFactory {

    private final InfrastructureConfigService configService;
    private final MessagePublisher defaultMessagePublisher; // Fallback
    private final KafkaTemplate<String, String> kafkaTemplate; // For Kafka provider

    // Cache of MessagePublisher instances per tenant
    private final Map<Long, CachedMessagePublisher> cache = new ConcurrentHashMap<>();

    // Cache TTL (60 minutes)
    private static final long CACHE_TTL_MS = 60 * 60 * 1000;

    public MessagingServiceFactory(InfrastructureConfigService configService,
                                    @Nullable MessagePublisher defaultMessagePublisher,
                                    KafkaTemplate<String, String> kafkaTemplate) {
        this.configService = configService;
        // Use provided default or fall back to Kafka-based publisher
        this.defaultMessagePublisher = defaultMessagePublisher != null
                ? defaultMessagePublisher
                : new KafkaMessagingService(kafkaTemplate, Map.of());
        this.kafkaTemplate = kafkaTemplate;
    }

    /**
     * Get message publisher for current tenant (from TenantContext)
     */
    public MessagePublisher getMessagePublisher() {
        Long tenantId = TenantContext.getTenantId();
        return getMessagePublisher(tenantId);
    }

    /**
     * Get message publisher for specific tenant
     * Uses caching to avoid repeated client initialization
     */
    public MessagePublisher getMessagePublisher(Long tenantId) {
        // Check cache first
        CachedMessagePublisher cached = cache.get(tenantId);
        if (cached != null && !cached.isExpired()) {
            log.debug("Using cached message publisher for tenant {}: provider={}",
                tenantId, cached.getPublisher().getProviderType());
            return cached.getPublisher();
        }

        // Cache miss or expired - create new instance
        MessagePublisher publisher = createMessagePublisher(tenantId);

        // Update cache
        cache.put(tenantId, new CachedMessagePublisher(publisher, System.currentTimeMillis() + CACHE_TTL_MS));

        log.info("Created and cached message publisher for tenant {}: provider={}",
            tenantId, publisher.getProviderType());

        return publisher;
    }

    /**
     * Invalidate cache for a tenant (called when configuration changes)
     */
    public void invalidateCache(Long tenantId) {
        cache.remove(tenantId);
        log.info("Invalidated message publisher cache for tenant {}", tenantId);
    }

    /**
     * Invalidate entire cache (called on application startup or admin command)
     */
    public void invalidateAll() {
        cache.clear();
        log.info("Invalidated all message publisher caches");
    }

    /**
     * Create message publisher instance based on tenant configuration
     */
    private MessagePublisher createMessagePublisher(Long tenantId) {
        try {
            // Get default messaging configuration for tenant
            TenantInfrastructureConfig config = configService.getDefaultConfig(
                tenantId,
                InfrastructureLayer.MESSAGING
            );

            ProviderType provider = config.getProviderType();
            Map<String, Object> providerConfig = config.getProviderConfig();

            log.debug("Creating message publisher for tenant {}: provider={}", tenantId, provider);

            // Create appropriate service based on provider type
            return switch (provider) {
                case AWS -> {
                    // AWS SQS/SNS
                    log.info("Using AWS SQS for messaging");
                    yield new SqsMessagingService(providerConfig);
                }
                case GCP -> {
                    // GCP Pub/Sub
                    log.info("Using GCP Pub/Sub for messaging");
                    yield new PubSubMessagingService(providerConfig);
                }
                case AZURE -> {
                    // Azure Event Hubs
                    log.info("Using Azure Event Hubs for messaging");
                    yield new EventHubsMessagingService(providerConfig);
                }
                case ON_PREMISE -> {
                    // Check if Kafka or Webhooks
                    String messagingType = (String) providerConfig.getOrDefault("type", "kafka");
                    if ("webhook".equalsIgnoreCase(messagingType)) {
                        yield new WebhookMessagingService(providerConfig);
                    } else {
                        yield new KafkaMessagingService(kafkaTemplate, providerConfig);
                    }
                }
            };

        } catch (Exception e) {
            log.error("Failed to create message publisher for tenant {}, falling back to default", tenantId, e);
            // Fallback to default message publisher on error
            return defaultMessagePublisher;
        }
    }

    /**
     * Cached message publisher with expiration time
     */
    private static class CachedMessagePublisher {
        private final MessagePublisher publisher;
        private final long expiresAt;

        public CachedMessagePublisher(MessagePublisher publisher, long expiresAt) {
            this.publisher = publisher;
            this.expiresAt = expiresAt;
        }

        public MessagePublisher getPublisher() {
            return publisher;
        }

        public boolean isExpired() {
            return System.currentTimeMillis() > expiresAt;
        }
    }
}
