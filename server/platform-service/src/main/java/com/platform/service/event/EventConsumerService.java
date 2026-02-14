package com.platform.service.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Kafka-specific event consumer.
 * Active when Kafka is enabled (default for ON_PREMISE).
 * Delegates actual processing to EventProcessingService.
 */
@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "platform.messaging.kafka.enabled", havingValue = "true", matchIfMissing = true)
public class EventConsumerService {

    private final EventProcessingService eventProcessingService;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @KafkaListener(topics = "platform.record.events", groupId = "platform-group")
    public void handleRecordEvent(ConsumerRecord<String, String> record) {
        processEvent(record, "RecordEvent");
    }

    @KafkaListener(topics = "platform.entity.events", groupId = "platform-group")
    public void handleEntityEvent(ConsumerRecord<String, String> record) {
        processEvent(record, "EntityEvent");
    }

    @KafkaListener(topics = "platform.auth.events", groupId = "platform-group")
    public void handleAuthEvent(ConsumerRecord<String, String> record) {
        processEvent(record, "AuthEvent");
    }

    @KafkaListener(topics = "platform.system.events", groupId = "platform-group")
    public void handleSystemEvent(ConsumerRecord<String, String> record) {
        processEvent(record, "SystemEvent");
    }

    private void processEvent(ConsumerRecord<String, String> record, String category) {
        try {
            eventProcessingService.processEvent(record.value(), category, "KAFKA");
        } catch (Exception e) {
            log.error("Failed to process {} from topic {}: {}",
                    category, record.topic(), e.getMessage(), e);
            sendToDeadLetter(record);
        }
    }

    private void sendToDeadLetter(ConsumerRecord<String, String> record) {
        try {
            kafkaTemplate.send("platform.dlq", record.key(), record.value());
            log.warn("Sent failed message to DLQ from topic {}", record.topic());
        } catch (Exception e) {
            log.error("Failed to send to DLQ: {}", e.getMessage());
        }
    }
}
