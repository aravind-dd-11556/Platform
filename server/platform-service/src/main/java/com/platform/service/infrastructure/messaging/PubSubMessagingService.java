package com.platform.service.infrastructure.messaging;

import com.google.api.core.ApiFuture;
import com.google.api.core.ApiFutureCallback;
import com.google.api.core.ApiFutures;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.pubsub.v1.Publisher;
import com.google.common.util.concurrent.MoreExecutors;
import com.google.protobuf.ByteString;
import com.google.pubsub.v1.PubsubMessage;
import com.google.pubsub.v1.TopicName;
import lombok.extern.slf4j.Slf4j;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * GCP Pub/Sub implementation of MessagePublisher
 * Uses Google Cloud Pub/Sub for real-time messaging
 *
 * Configuration keys:
 * - projectId: GCP project ID [required]
 * - credentialsJson: Service account JSON key string [required]
 * - topicPrefix: Topic name prefix (default: "platform-")
 */
@Slf4j
public class PubSubMessagingService implements MessagePublisher {

    private final String projectId;
    private final GoogleCredentials credentials;
    private final String topicPrefix;
    private final Map<String, Publisher> publisherCache = new ConcurrentHashMap<>();

    public PubSubMessagingService(Map<String, Object> config) {
        this.projectId = (String) config.get("projectId");
        this.topicPrefix = (String) config.getOrDefault("topicPrefix", "platform-");
        String credentialsJson = (String) config.get("credentialsJson");

        if (projectId == null || credentialsJson == null) {
            throw new IllegalArgumentException("projectId and credentialsJson are required for GCP Pub/Sub");
        }

        try {
            this.credentials = GoogleCredentials.fromStream(
                    new ByteArrayInputStream(credentialsJson.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid GCP credentials JSON", e);
        }

        log.info("Initialized PubSubMessagingService: projectId={}", projectId);
    }

    @Override
    public PublishResult publish(String topic, String key, String payload) {
        try {
            Publisher publisher = getOrCreatePublisher(topic);

            PubsubMessage.Builder messageBuilder = PubsubMessage.newBuilder()
                    .setData(ByteString.copyFromUtf8(payload))
                    .putAttributes("partitionKey", key)
                    .putAttributes("sourceTopic", topic);

            ApiFuture<String> future = publisher.publish(messageBuilder.build());
            String messageId = future.get(); // Block for sync

            log.debug("Published to Pub/Sub: topic={}, messageId={}", topic, messageId);
            return PublishResult.success(topic, key, messageId);

        } catch (Exception e) {
            log.error("Failed to publish to Pub/Sub: topic={}, error={}", topic, e.getMessage(), e);
            return PublishResult.failure(topic, key, e.getMessage());
        }
    }

    @Override
    public CompletableFuture<PublishResult> publishAsync(String topic, String key, String payload) {
        CompletableFuture<PublishResult> result = new CompletableFuture<>();

        try {
            Publisher publisher = getOrCreatePublisher(topic);

            PubsubMessage message = PubsubMessage.newBuilder()
                    .setData(ByteString.copyFromUtf8(payload))
                    .putAttributes("partitionKey", key)
                    .putAttributes("sourceTopic", topic)
                    .build();

            ApiFuture<String> future = publisher.publish(message);

            ApiFutures.addCallback(future, new ApiFutureCallback<>() {
                @Override
                public void onSuccess(String messageId) {
                    log.debug("Published to Pub/Sub (async): topic={}, messageId={}", topic, messageId);
                    result.complete(PublishResult.success(topic, key, messageId));
                }

                @Override
                public void onFailure(Throwable t) {
                    log.error("Failed to publish to Pub/Sub (async): topic={}, error={}", topic, t.getMessage());
                    result.complete(PublishResult.failure(topic, key, t.getMessage()));
                }
            }, MoreExecutors.directExecutor());

        } catch (Exception e) {
            result.complete(PublishResult.failure(topic, key, e.getMessage()));
        }

        return result;
    }

    @Override
    public PublishResult publishWithHeaders(String topic, String key, String payload, Map<String, String> headers) {
        try {
            Publisher publisher = getOrCreatePublisher(topic);

            PubsubMessage.Builder messageBuilder = PubsubMessage.newBuilder()
                    .setData(ByteString.copyFromUtf8(payload))
                    .putAttributes("partitionKey", key)
                    .putAttributes("sourceTopic", topic);

            // Add custom headers as Pub/Sub attributes
            headers.forEach(messageBuilder::putAttributes);

            ApiFuture<String> future = publisher.publish(messageBuilder.build());
            String messageId = future.get();

            log.debug("Published to Pub/Sub with headers: topic={}, messageId={}", topic, messageId);
            return PublishResult.success(topic, key, messageId);

        } catch (Exception e) {
            log.error("Failed to publish to Pub/Sub with headers: topic={}, error={}", topic, e.getMessage(), e);
            return PublishResult.failure(topic, key, e.getMessage());
        }
    }

    @Override
    public String getProviderType() {
        return "GCP_PUBSUB";
    }

    @Override
    public boolean isHealthy() {
        try {
            // Check credentials validity
            credentials.refreshIfExpired();
            return true;
        } catch (Exception e) {
            log.warn("GCP Pub/Sub health check failed: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Get or create a Publisher for the given topic
     * Maps platform topic names: platform.record.events -> platform-record-events
     */
    private Publisher getOrCreatePublisher(String topic) throws Exception {
        String pubsubTopicName = topicPrefix + topic.replace(".", "-");
        return publisherCache.computeIfAbsent(pubsubTopicName, name -> {
            try {
                TopicName topicNameObj = TopicName.of(projectId, name);
                return Publisher.newBuilder(topicNameObj)
                        .setCredentialsProvider(() -> credentials)
                        .build();
            } catch (Exception e) {
                throw new RuntimeException("Failed to create Pub/Sub publisher for topic: " + name, e);
            }
        });
    }
}
