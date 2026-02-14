package com.platform.service.infrastructure.messaging;

import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.MessageAttributeValue;
import software.amazon.awssdk.services.sns.model.PublishRequest;
import software.amazon.awssdk.services.sns.model.PublishResponse;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.GetQueueUrlRequest;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;
import software.amazon.awssdk.services.sqs.model.SendMessageResponse;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * AWS SQS/SNS implementation of MessagePublisher
 * Uses SQS for point-to-point queuing and SNS for fan-out pub/sub
 *
 * Configuration keys:
 * - region: AWS region (e.g., us-east-1) [required]
 * - accessKeyId: AWS access key [required]
 * - secretAccessKey: AWS secret key [required]
 * - mode: "sqs" or "sns" (default: "sqs")
 * - queuePrefix: SQS queue name prefix (default: "platform-")
 * - snsTopicArnPrefix: SNS topic ARN prefix for sns mode
 */
@Slf4j
public class SqsMessagingService implements MessagePublisher {

    private final SqsClient sqsClient;
    private final SnsClient snsClient;
    private final Map<String, Object> config;
    private final String mode; // "sqs" or "sns"
    private final String queuePrefix;
    private final String snsTopicArnPrefix;
    private final Map<String, String> queueUrlCache = new HashMap<>();

    public SqsMessagingService(Map<String, Object> config) {
        this.config = config;
        this.mode = ((String) config.getOrDefault("mode", "sqs")).toLowerCase();
        this.queuePrefix = (String) config.getOrDefault("queuePrefix", "platform-");
        this.snsTopicArnPrefix = (String) config.getOrDefault("snsTopicArnPrefix", "");

        String region = (String) config.get("region");
        String accessKeyId = (String) config.get("accessKeyId");
        String secretAccessKey = (String) config.get("secretAccessKey");

        if (region == null || accessKeyId == null || secretAccessKey == null) {
            throw new IllegalArgumentException("region, accessKeyId, and secretAccessKey are required for SQS/SNS");
        }

        StaticCredentialsProvider credentialsProvider = StaticCredentialsProvider.create(
                AwsBasicCredentials.create(accessKeyId, secretAccessKey));

        this.sqsClient = SqsClient.builder()
                .region(Region.of(region))
                .credentialsProvider(credentialsProvider)
                .build();

        this.snsClient = SnsClient.builder()
                .region(Region.of(region))
                .credentialsProvider(credentialsProvider)
                .build();

        log.info("Initialized SqsMessagingService: region={}, mode={}", region, mode);
    }

    @Override
    public PublishResult publish(String topic, String key, String payload) {
        try {
            if ("sns".equals(mode)) {
                return publishViaSns(topic, key, payload, Map.of());
            }
            return publishViaSqs(topic, key, payload, Map.of());
        } catch (Exception e) {
            log.error("Failed to publish to AWS {}: topic={}, error={}", mode.toUpperCase(), topic, e.getMessage(), e);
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
            if ("sns".equals(mode)) {
                return publishViaSns(topic, key, payload, headers);
            }
            return publishViaSqs(topic, key, payload, headers);
        } catch (Exception e) {
            log.error("Failed to publish to AWS {}: topic={}, error={}", mode.toUpperCase(), topic, e.getMessage(), e);
            return PublishResult.failure(topic, key, e.getMessage());
        }
    }

    @Override
    public String getProviderType() {
        return "AWS_" + mode.toUpperCase();
    }

    @Override
    public boolean isHealthy() {
        try {
            // List queues as a health check
            sqsClient.listQueues(b -> b.maxResults(1));
            return true;
        } catch (Exception e) {
            log.warn("AWS SQS health check failed: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Publish via SQS (point-to-point)
     * Maps platform topic names to SQS queue names: platform.record.events -> platform-record-events
     */
    private PublishResult publishViaSqs(String topic, String key, String payload, Map<String, String> headers) {
        String queueName = queuePrefix + topic.replace(".", "-");
        String queueUrl = resolveQueueUrl(queueName);

        SendMessageRequest.Builder requestBuilder = SendMessageRequest.builder()
                .queueUrl(queueUrl)
                .messageBody(payload)
                .messageGroupId(key); // Use key as group ID for FIFO queues

        // Add message attributes from headers
        if (!headers.isEmpty()) {
            Map<String, software.amazon.awssdk.services.sqs.model.MessageAttributeValue> attributes = new HashMap<>();
            headers.forEach((k, v) -> attributes.put(k,
                    software.amazon.awssdk.services.sqs.model.MessageAttributeValue.builder()
                            .stringValue(v)
                            .dataType("String")
                            .build()));
            // Add the key as an attribute
            attributes.put("partitionKey",
                    software.amazon.awssdk.services.sqs.model.MessageAttributeValue.builder()
                            .stringValue(key)
                            .dataType("String")
                            .build());
            requestBuilder.messageAttributes(attributes);
        }

        SendMessageResponse response = sqsClient.sendMessage(requestBuilder.build());

        log.debug("Published to SQS: queue={}, messageId={}", queueName, response.messageId());
        return PublishResult.builder()
                .success(true)
                .topic(topic)
                .key(key)
                .messageId(response.messageId())
                .timestamp(System.currentTimeMillis())
                .providerMetadata("queue=" + queueName)
                .build();
    }

    /**
     * Publish via SNS (fan-out pub/sub)
     */
    private PublishResult publishViaSns(String topic, String key, String payload, Map<String, String> headers) {
        String topicArn = snsTopicArnPrefix + topic.replace(".", "-");

        PublishRequest.Builder requestBuilder = PublishRequest.builder()
                .topicArn(topicArn)
                .message(payload)
                .subject(topic);

        // Add message attributes from headers
        if (!headers.isEmpty()) {
            Map<String, MessageAttributeValue> attributes = new HashMap<>();
            headers.forEach((k, v) -> attributes.put(k,
                    MessageAttributeValue.builder()
                            .stringValue(v)
                            .dataType("String")
                            .build()));
            requestBuilder.messageAttributes(attributes);
        }

        PublishResponse response = snsClient.publish(requestBuilder.build());

        log.debug("Published to SNS: topicArn={}, messageId={}", topicArn, response.messageId());
        return PublishResult.builder()
                .success(true)
                .topic(topic)
                .key(key)
                .messageId(response.messageId())
                .timestamp(System.currentTimeMillis())
                .providerMetadata("topicArn=" + topicArn)
                .build();
    }

    /**
     * Resolve SQS queue URL from queue name (cached)
     */
    private String resolveQueueUrl(String queueName) {
        return queueUrlCache.computeIfAbsent(queueName, name -> {
            GetQueueUrlRequest request = GetQueueUrlRequest.builder()
                    .queueName(name)
                    .build();
            return sqsClient.getQueueUrl(request).queueUrl();
        });
    }
}
