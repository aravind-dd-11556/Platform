package com.platform.service.infrastructure.messaging;

import com.azure.messaging.eventhubs.EventData;
import com.azure.messaging.eventhubs.EventDataBatch;
import com.azure.messaging.eventhubs.EventHubClientBuilder;
import com.azure.messaging.eventhubs.EventHubProducerClient;
import com.azure.messaging.eventhubs.models.CreateBatchOptions;
import lombok.extern.slf4j.Slf4j;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Azure Event Hubs implementation of MessagePublisher
 * Uses Azure Event Hubs for real-time event streaming
 *
 * Configuration keys:
 * - connectionString: Event Hubs namespace connection string [required]
 * - eventHubPrefix: Event Hub name prefix (default: "platform-")
 *
 * Topic mapping: platform.record.events -> platform-record-events (Event Hub name)
 * The key is used as partition key for ordered delivery within a partition
 */
@Slf4j
public class EventHubsMessagingService implements MessagePublisher {

    private final String connectionString;
    private final String eventHubPrefix;
    private final Map<String, EventHubProducerClient> producerCache = new ConcurrentHashMap<>();

    public EventHubsMessagingService(Map<String, Object> config) {
        this.connectionString = (String) config.get("connectionString");
        this.eventHubPrefix = (String) config.getOrDefault("eventHubPrefix", "platform-");

        if (connectionString == null || connectionString.isEmpty()) {
            throw new IllegalArgumentException("connectionString is required for Azure Event Hubs");
        }

        log.info("Initialized EventHubsMessagingService with prefix: {}", eventHubPrefix);
    }

    @Override
    public PublishResult publish(String topic, String key, String payload) {
        try {
            String eventHubName = mapTopicToEventHub(topic);
            EventHubProducerClient producer = getOrCreateProducer(eventHubName);

            // Create event data
            EventData eventData = new EventData(payload.getBytes(StandardCharsets.UTF_8));
            eventData.getProperties().put("partitionKey", key);
            eventData.getProperties().put("sourceTopic", topic);

            // Create batch with partition key for ordering
            CreateBatchOptions batchOptions = new CreateBatchOptions()
                    .setPartitionKey(key);

            EventDataBatch batch = producer.createBatch(batchOptions);
            if (!batch.tryAdd(eventData)) {
                log.error("Event too large for Event Hub batch: topic={}", topic);
                return PublishResult.failure(topic, key, "Event too large for batch");
            }

            producer.send(batch);

            String messageId = UUID.randomUUID().toString();
            log.debug("Published to Event Hubs: eventHub={}, key={}, messageId={}", eventHubName, key, messageId);
            return PublishResult.builder()
                    .success(true)
                    .topic(topic)
                    .key(key)
                    .messageId(messageId)
                    .timestamp(System.currentTimeMillis())
                    .providerMetadata("eventHub=" + eventHubName)
                    .build();

        } catch (Exception e) {
            log.error("Failed to publish to Event Hubs: topic={}, error={}", topic, e.getMessage(), e);
            return PublishResult.failure(topic, key, e.getMessage());
        }
    }

    @Override
    public CompletableFuture<PublishResult> publishAsync(String topic, String key, String payload) {
        return CompletableFuture.supplyAsync(() -> publish(topic, key, payload));
    }

    @Override
    public PublishResult publishWithHeaders(String topic, String key, String payload, Map<String, String> headers) {
        try {
            String eventHubName = mapTopicToEventHub(topic);
            EventHubProducerClient producer = getOrCreateProducer(eventHubName);

            EventData eventData = new EventData(payload.getBytes(StandardCharsets.UTF_8));
            eventData.getProperties().put("partitionKey", key);
            eventData.getProperties().put("sourceTopic", topic);
            // Add custom headers as event properties
            headers.forEach((k, v) -> eventData.getProperties().put(k, v));

            CreateBatchOptions batchOptions = new CreateBatchOptions()
                    .setPartitionKey(key);

            EventDataBatch batch = producer.createBatch(batchOptions);
            if (!batch.tryAdd(eventData)) {
                return PublishResult.failure(topic, key, "Event too large for batch");
            }

            producer.send(batch);

            String messageId = UUID.randomUUID().toString();
            log.debug("Published to Event Hubs with headers: eventHub={}, messageId={}", eventHubName, messageId);
            return PublishResult.builder()
                    .success(true)
                    .topic(topic)
                    .key(key)
                    .messageId(messageId)
                    .timestamp(System.currentTimeMillis())
                    .providerMetadata("eventHub=" + eventHubName)
                    .build();

        } catch (Exception e) {
            log.error("Failed to publish to Event Hubs with headers: topic={}, error={}", topic, e.getMessage(), e);
            return PublishResult.failure(topic, key, e.getMessage());
        }
    }

    @Override
    public String getProviderType() {
        return "AZURE_EVENTHUBS";
    }

    @Override
    public boolean isHealthy() {
        try {
            // Try to get properties of the first cached producer
            if (!producerCache.isEmpty()) {
                producerCache.values().iterator().next().getEventHubProperties();
            }
            return true;
        } catch (Exception e) {
            log.warn("Azure Event Hubs health check failed: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Map platform topic name to Azure Event Hub name
     * platform.record.events -> platform-record-events
     */
    private String mapTopicToEventHub(String topic) {
        return eventHubPrefix + topic.replace(".", "-");
    }

    /**
     * Get or create an EventHubProducerClient for the given Event Hub name
     */
    private EventHubProducerClient getOrCreateProducer(String eventHubName) {
        return producerCache.computeIfAbsent(eventHubName, name ->
                new EventHubClientBuilder()
                        .connectionString(connectionString, name)
                        .buildProducerClient()
        );
    }
}
