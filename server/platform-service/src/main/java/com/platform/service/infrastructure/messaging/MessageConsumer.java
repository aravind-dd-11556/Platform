package com.platform.service.infrastructure.messaging;

import java.util.Map;

/**
 * Abstraction layer for message consumption across different providers
 * (Kafka, SQS, Pub/Sub, Event Hubs)
 *
 * Enables per-tenant messaging provider selection
 */
public interface MessageConsumer {

    /**
     * Subscribe to a topic and register a message handler
     *
     * @param topic The topic/queue name to subscribe to
     * @param groupId The consumer group ID (for Kafka-style semantics)
     * @param handler The message handler callback
     */
    void subscribe(String topic, String groupId, MessageHandler handler);

    /**
     * Unsubscribe from a topic
     *
     * @param topic The topic to unsubscribe from
     */
    void unsubscribe(String topic);

    /**
     * Start consuming messages (begin polling/listening)
     */
    void start();

    /**
     * Stop consuming messages (stop polling/listening)
     */
    void stop();

    /**
     * Get the provider type of this messaging service
     *
     * @return Provider type string (e.g., "KAFKA", "SQS")
     */
    String getProviderType();

    /**
     * Functional interface for handling consumed messages
     */
    @FunctionalInterface
    interface MessageHandler {
        /**
         * Handle a consumed message
         *
         * @param message The consumed message
         */
        void handle(ConsumedMessage message);
    }

    /**
     * Represents a message consumed from a topic
     */
    class ConsumedMessage {
        private final String topic;
        private final String key;
        private final String payload;
        private final Map<String, String> headers;
        private final long offset;
        private final long timestamp;

        public ConsumedMessage(String topic, String key, String payload,
                               Map<String, String> headers, long offset, long timestamp) {
            this.topic = topic;
            this.key = key;
            this.payload = payload;
            this.headers = headers;
            this.offset = offset;
            this.timestamp = timestamp;
        }

        public String getTopic() { return topic; }
        public String getKey() { return key; }
        public String getPayload() { return payload; }
        public Map<String, String> getHeaders() { return headers; }
        public long getOffset() { return offset; }
        public long getTimestamp() { return timestamp; }
    }
}
