package com.platform.service.event;

import com.platform.model.entity.infrastructure.InfrastructureLayer;
import com.platform.model.entity.infrastructure.ProviderType;
import com.platform.model.entity.infrastructure.TenantInfrastructureConfig;
import com.platform.repository.infrastructure.TenantInfrastructureConfigRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.DeleteMessageRequest;
import software.amazon.awssdk.services.sqs.model.Message;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageRequest;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages cloud messaging consumers (SQS, PubSub, EventHubs) for tenants
 * that use non-Kafka messaging providers.
 *
 * On startup and periodically, checks tenant_infrastructure_config for MESSAGING
 * configurations with cloud providers, and polls/subscribes accordingly.
 *
 * Kafka consumers are handled separately by EventConsumerService via @KafkaListener.
 */
@Component
@Slf4j
@ConditionalOnProperty(name = "platform.messaging.cloud-consumers.enabled", havingValue = "true")
public class CloudEventConsumerManager {

    private final TenantInfrastructureConfigRepository configRepository;
    private final EventProcessingService eventProcessingService;

    // Active SQS consumers keyed by tenantId
    private final Map<Long, SqsClient> activeSqsConsumers = new ConcurrentHashMap<>();

    // Known cloud tenant configs (to detect changes)
    private final Map<Long, ProviderType> knownTenantProviders = new ConcurrentHashMap<>();

    // Standard platform event topics/queues
    private static final List<String> EVENT_TOPICS = List.of(
            "platform.record.events",
            "platform.entity.events",
            "platform.auth.events",
            "platform.system.events"
    );

    public CloudEventConsumerManager(TenantInfrastructureConfigRepository configRepository,
                                      EventProcessingService eventProcessingService) {
        this.configRepository = configRepository;
        this.eventProcessingService = eventProcessingService;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        log.info("CloudEventConsumerManager starting — scanning for cloud messaging configs");
        refreshCloudConsumers();
    }

    /**
     * Periodically poll SQS queues for cloud tenants.
     * PubSub and EventHubs use push-based subscribers registered at startup.
     */
    @Scheduled(fixedDelayString = "${platform.messaging.cloud-consumers.poll-interval-ms:5000}")
    public void pollCloudQueues() {
        for (Map.Entry<Long, SqsClient> entry : activeSqsConsumers.entrySet()) {
            Long tenantId = entry.getKey();
            SqsClient sqsClient = entry.getValue();
            pollSqsQueues(tenantId, sqsClient);
        }
    }

    /**
     * Periodically refresh cloud consumer registrations (every 5 minutes).
     * Detects new/changed/removed cloud messaging configs.
     */
    @Scheduled(fixedDelayString = "${platform.messaging.cloud-consumers.refresh-interval-ms:300000}")
    public void refreshCloudConsumers() {
        try {
            List<TenantInfrastructureConfig> cloudConfigs = configRepository
                    .findByInfrastructureLayerAndIsActiveTrueAndStatusNot(
                            InfrastructureLayer.MESSAGING, "DELETED");

            Set<Long> activeCloudTenants = new HashSet<>();

            for (TenantInfrastructureConfig config : cloudConfigs) {
                ProviderType provider = config.getProviderType();
                Long tenantId = config.getTenantId();

                // Skip ON_PREMISE (handled by Kafka @KafkaListener)
                if (provider == ProviderType.ON_PREMISE) continue;

                activeCloudTenants.add(tenantId);

                // Check if already registered with same provider
                if (knownTenantProviders.get(tenantId) == provider) continue;

                // New or changed — register consumer
                registerCloudConsumer(tenantId, provider, config.getProviderConfig());
                knownTenantProviders.put(tenantId, provider);
            }

            // Remove consumers for tenants no longer using cloud providers
            Set<Long> toRemove = new HashSet<>(knownTenantProviders.keySet());
            toRemove.removeAll(activeCloudTenants);
            for (Long tenantId : toRemove) {
                deregisterCloudConsumer(tenantId);
                knownTenantProviders.remove(tenantId);
            }

            if (!knownTenantProviders.isEmpty()) {
                log.info("Active cloud messaging consumers: {}", knownTenantProviders);
            }

        } catch (Exception e) {
            log.error("Failed to refresh cloud consumers: {}", e.getMessage(), e);
        }
    }

    private void registerCloudConsumer(Long tenantId, ProviderType provider,
                                        Map<String, Object> providerConfig) {
        switch (provider) {
            case AWS -> registerSqsConsumer(tenantId, providerConfig);
            case GCP -> log.info("GCP Pub/Sub consumer for tenant {} — push subscription configured externally", tenantId);
            case AZURE -> log.info("Azure Event Hubs consumer for tenant {} — processor configured externally", tenantId);
            default -> log.warn("Unsupported cloud provider for consumer: {}", provider);
        }
    }

    private void deregisterCloudConsumer(Long tenantId) {
        SqsClient removed = activeSqsConsumers.remove(tenantId);
        if (removed != null) {
            removed.close();
            log.info("Deregistered SQS consumer for tenant {}", tenantId);
        }
    }

    private void registerSqsConsumer(Long tenantId, Map<String, Object> config) {
        try {
            String region = (String) config.getOrDefault("region", "us-east-1");
            String accessKeyId = (String) config.get("accessKeyId");
            String secretAccessKey = (String) config.get("secretAccessKey");

            var builder = SqsClient.builder()
                    .region(Region.of(region));

            if (accessKeyId != null && secretAccessKey != null) {
                builder.credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(accessKeyId, secretAccessKey)));
            }

            SqsClient sqsClient = builder.build();

            // Close old client if exists
            SqsClient old = activeSqsConsumers.put(tenantId, sqsClient);
            if (old != null) old.close();

            log.info("Registered SQS consumer for tenant {} in region {}", tenantId, region);

        } catch (Exception e) {
            log.error("Failed to register SQS consumer for tenant {}: {}", tenantId, e.getMessage(), e);
        }
    }

    private void pollSqsQueues(Long tenantId, SqsClient sqsClient) {
        for (String topic : EVENT_TOPICS) {
            try {
                // SQS queue URL format: topic name with dots replaced by dashes
                String queueName = topic.replace(".", "-");
                String queueUrl = resolveQueueUrl(sqsClient, queueName);
                if (queueUrl == null) continue;

                ReceiveMessageRequest request = ReceiveMessageRequest.builder()
                        .queueUrl(queueUrl)
                        .maxNumberOfMessages(10)
                        .waitTimeSeconds(1)
                        .build();

                List<Message> messages = sqsClient.receiveMessage(request).messages();
                for (Message msg : messages) {
                    try {
                        String category = eventProcessingService.categoryFromTopic(topic);
                        eventProcessingService.processEvent(msg.body(), category, "SQS");

                        // Delete after successful processing
                        sqsClient.deleteMessage(DeleteMessageRequest.builder()
                                .queueUrl(queueUrl)
                                .receiptHandle(msg.receiptHandle())
                                .build());
                    } catch (Exception e) {
                        log.error("Failed to process SQS message for tenant {}: {}", tenantId, e.getMessage());
                        // Message will become visible again after visibility timeout
                    }
                }
            } catch (Exception e) {
                log.debug("SQS poll error for tenant {} topic {}: {}", tenantId, topic, e.getMessage());
            }
        }
    }

    private String resolveQueueUrl(SqsClient sqsClient, String queueName) {
        try {
            return sqsClient.getQueueUrl(r -> r.queueName(queueName)).queueUrl();
        } catch (Exception e) {
            log.debug("Queue {} not found: {}", queueName, e.getMessage());
            return null;
        }
    }
}
