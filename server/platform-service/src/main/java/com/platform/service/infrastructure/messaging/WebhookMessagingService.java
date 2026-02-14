package com.platform.service.infrastructure.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Webhook (HTTP POST) implementation of MessagePublisher
 * Delivers messages via HTTP POST to configured endpoint URLs
 *
 * Configuration keys:
 * - baseUrl: Base webhook URL (required)
 * - signingSecret: HMAC signing secret for webhook verification (optional)
 * - timeoutSeconds: HTTP request timeout (default: 10)
 */
@Slf4j
public class WebhookMessagingService implements MessagePublisher {

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final Map<String, Object> config;
    private final String baseUrl;
    private final int timeoutSeconds;

    public WebhookMessagingService(Map<String, Object> config) {
        this.config = config;
        this.baseUrl = (String) config.get("baseUrl");
        this.timeoutSeconds = (int) config.getOrDefault("timeoutSeconds", 10);
        this.objectMapper = new ObjectMapper();
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(timeoutSeconds))
                .build();

        if (baseUrl == null || baseUrl.isEmpty()) {
            throw new IllegalArgumentException("baseUrl is required for WebhookMessagingService");
        }

        log.info("Initialized WebhookMessagingService with baseUrl: {}", baseUrl);
    }

    @Override
    public PublishResult publish(String topic, String key, String payload) {
        try {
            String url = baseUrl + "/events/" + topic;
            String messageId = UUID.randomUUID().toString();

            // Build webhook payload
            Map<String, Object> webhookPayload = Map.of(
                    "messageId", messageId,
                    "topic", topic,
                    "key", key,
                    "payload", objectMapper.readValue(payload, Object.class),
                    "timestamp", System.currentTimeMillis()
            );

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Content-Type", "application/json")
                    .header("X-Webhook-Event-Type", topic)
                    .header("X-Webhook-Message-Id", messageId)
                    .timeout(Duration.ofSeconds(timeoutSeconds))
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(webhookPayload)))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                log.debug("Webhook delivered successfully: url={}, status={}", url, response.statusCode());
                return PublishResult.success(topic, key, messageId);
            } else {
                log.error("Webhook delivery failed: url={}, status={}, body={}",
                        url, response.statusCode(), response.body());
                return PublishResult.failure(topic, key,
                        "HTTP " + response.statusCode() + ": " + response.body());
            }

        } catch (Exception e) {
            log.error("Failed to deliver webhook: topic={}, error={}", topic, e.getMessage());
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
            String url = baseUrl + "/events/" + topic;
            String messageId = UUID.randomUUID().toString();

            Map<String, Object> webhookPayload = Map.of(
                    "messageId", messageId,
                    "topic", topic,
                    "key", key,
                    "payload", objectMapper.readValue(payload, Object.class),
                    "timestamp", System.currentTimeMillis(),
                    "headers", headers
            );

            HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Content-Type", "application/json")
                    .header("X-Webhook-Event-Type", topic)
                    .header("X-Webhook-Message-Id", messageId)
                    .timeout(Duration.ofSeconds(timeoutSeconds));

            // Add custom headers
            headers.forEach(requestBuilder::header);

            HttpRequest request = requestBuilder
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(webhookPayload)))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                log.debug("Webhook delivered successfully with headers: url={}, status={}", url, response.statusCode());
                return PublishResult.success(topic, key, messageId);
            } else {
                return PublishResult.failure(topic, key,
                        "HTTP " + response.statusCode() + ": " + response.body());
            }

        } catch (Exception e) {
            log.error("Failed to deliver webhook with headers: topic={}, error={}", topic, e.getMessage());
            return PublishResult.failure(topic, key, e.getMessage());
        }
    }

    @Override
    public String getProviderType() {
        return "WEBHOOK";
    }

    @Override
    public boolean isHealthy() {
        try {
            // Simple health check - ping the base URL
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl))
                    .timeout(Duration.ofSeconds(5))
                    .method("HEAD", HttpRequest.BodyPublishers.noBody())
                    .build();

            HttpResponse<Void> response = httpClient.send(request, HttpResponse.BodyHandlers.discarding());
            return response.statusCode() >= 200 && response.statusCode() < 500;
        } catch (Exception e) {
            log.warn("Webhook health check failed: {}", e.getMessage());
            return false;
        }
    }
}
