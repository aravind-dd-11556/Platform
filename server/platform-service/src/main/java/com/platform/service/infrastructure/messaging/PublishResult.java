package com.platform.service.infrastructure.messaging;

import lombok.Builder;
import lombok.Data;

/**
 * Result of a message publishing operation
 * Contains information about whether the message was successfully published
 */
@Data
@Builder
public class PublishResult {

    /**
     * Whether the message was successfully published
     */
    private boolean success;

    /**
     * The topic/queue where the message was published
     */
    private String topic;

    /**
     * The message key
     */
    private String key;

    /**
     * Provider-specific message ID or offset
     * (e.g., Kafka offset, SQS message ID, webhook delivery ID)
     */
    private String messageId;

    /**
     * Error message if publication failed
     */
    private String errorMessage;

    /**
     * Timestamp when the message was published (milliseconds since epoch)
     */
    private long timestamp;

    /**
     * Provider-specific metadata
     */
    private String providerMetadata;

    /**
     * Create a successful publish result
     */
    public static PublishResult success(String topic, String key, String messageId) {
        return PublishResult.builder()
                .success(true)
                .topic(topic)
                .key(key)
                .messageId(messageId)
                .timestamp(System.currentTimeMillis())
                .build();
    }

    /**
     * Create a failed publish result
     */
    public static PublishResult failure(String topic, String key, String errorMessage) {
        return PublishResult.builder()
                .success(false)
                .topic(topic)
                .key(key)
                .errorMessage(errorMessage)
                .timestamp(System.currentTimeMillis())
                .build();
    }
}
