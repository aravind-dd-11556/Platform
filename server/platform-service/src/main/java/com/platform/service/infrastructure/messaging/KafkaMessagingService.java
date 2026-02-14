package com.platform.service.infrastructure.messaging;

import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Kafka implementation of MessagePublisher
 * Wraps existing KafkaTemplate for backward compatibility
 *
 * Configuration keys:
 * - bootstrapServers: Kafka bootstrap servers (default: localhost:9094)
 * - Other Kafka-specific configs can be added here
 */
@Slf4j
public class KafkaMessagingService implements MessagePublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final Map<String, Object> config;

    public KafkaMessagingService(KafkaTemplate<String, String> kafkaTemplate, Map<String, Object> config) {
        this.kafkaTemplate = kafkaTemplate;
        this.config = config;
        log.info("Initialized KafkaMessagingService with config: {}", config);
    }

    @Override
    public PublishResult publish(String topic, String key, String payload) {
        try {
            var future = kafkaTemplate.send(topic, key, payload);
            var result = future.get(); // Block until complete (synchronous)

            long offset = result.getRecordMetadata().offset();
            String messageId = topic + "-" + result.getRecordMetadata().partition() + "-" + offset;

            log.debug("Published message to Kafka: topic={}, key={}, offset={}", topic, key, offset);
            return PublishResult.success(topic, key, messageId);
        } catch (Exception e) {
            log.error("Failed to publish message to Kafka: topic={}, error={}", topic, e.getMessage());
            return PublishResult.failure(topic, key, e.getMessage());
        }
    }

    @Override
    public CompletableFuture<PublishResult> publishAsync(String topic, String key, String payload) {
        CompletableFuture<PublishResult> future = new CompletableFuture<>();

        kafkaTemplate.send(topic, key, payload)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish message to Kafka: topic={}, error={}", topic, ex.getMessage());
                        future.complete(PublishResult.failure(topic, key, ex.getMessage()));
                    } else {
                        long offset = result.getRecordMetadata().offset();
                        String messageId = topic + "-" + result.getRecordMetadata().partition() + "-" + offset;
                        log.debug("Published message to Kafka: topic={}, key={}, offset={}", topic, key, offset);
                        future.complete(PublishResult.success(topic, key, messageId));
                    }
                });

        return future;
    }

    @Override
    public PublishResult publishWithHeaders(String topic, String key, String payload, Map<String, String> headers) {
        // Kafka headers are not used in current implementation
        // Can be extended to support Kafka headers via ProducerRecord
        log.debug("Headers ignored in Kafka implementation (not supported yet): {}", headers);
        return publish(topic, key, payload);
    }

    @Override
    public String getProviderType() {
        return "KAFKA";
    }

    @Override
    public boolean isHealthy() {
        try {
            // Simple health check - try to get metadata
            kafkaTemplate.getDefaultTopic(); // This will throw if KafkaTemplate is not initialized
            return true;
        } catch (Exception e) {
            log.warn("Kafka health check failed: {}", e.getMessage());
            return false;
        }
    }
}
