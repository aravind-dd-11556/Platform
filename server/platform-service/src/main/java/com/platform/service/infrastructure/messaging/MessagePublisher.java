package com.platform.service.infrastructure.messaging;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Abstraction layer for message publishing across different providers
 * (Kafka, SQS/SNS, Pub/Sub, Event Hubs, Webhooks)
 *
 * Enables per-tenant messaging provider selection and multi-cloud deployments
 */
public interface MessagePublisher {

    /**
     * Publish a message synchronously
     *
     * @param topic The topic/queue name (e.g., "platform.record.events")
     * @param key The message key (for partitioning, can be tenantId)
     * @param payload The message payload (JSON string)
     * @return PublishResult containing success status and metadata
     */
    PublishResult publish(String topic, String key, String payload);

    /**
     * Publish a message asynchronously
     *
     * @param topic The topic/queue name
     * @param key The message key
     * @param payload The message payload (JSON string)
     * @return CompletableFuture that completes with PublishResult
     */
    CompletableFuture<PublishResult> publishAsync(String topic, String key, String payload);

    /**
     * Publish a message with additional headers/metadata
     *
     * @param topic The topic/queue name
     * @param key The message key
     * @param payload The message payload (JSON string)
     * @param headers Additional headers/metadata
     * @return PublishResult containing success status and metadata
     */
    PublishResult publishWithHeaders(String topic, String key, String payload, Map<String, String> headers);

    /**
     * Get the provider type of this messaging service
     *
     * @return Provider type string (e.g., "KAFKA", "WEBHOOK", "SQS")
     */
    String getProviderType();

    /**
     * Check if the messaging service is healthy and available
     *
     * @return true if healthy, false otherwise
     */
    boolean isHealthy();
}
