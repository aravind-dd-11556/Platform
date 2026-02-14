package com.platform.service.webhook;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.platform.common.context.TenantContext;
import com.platform.common.exception.PlatformException;
import com.platform.model.dto.webhook.WebhookDeliveryResponse;
import com.platform.model.dto.webhook.WebhookEndpointRequest;
import com.platform.model.dto.webhook.WebhookEndpointResponse;
import com.platform.model.entity.webhook.WebhookDelivery;
import com.platform.model.entity.webhook.WebhookDelivery.DeliveryStatus;
import com.platform.model.entity.webhook.WebhookEndpoint;
import com.platform.model.mapper.WebhookMapper;
import com.platform.repository.webhook.WebhookDeliveryRepository;
import com.platform.repository.webhook.WebhookEndpointRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.*;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestTemplate;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class WebhookService {

    private final WebhookEndpointRepository webhookRepo;
    private final WebhookDeliveryRepository deliveryRepo;
    private final WebhookMapper mapper;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    /**
     * Create new webhook endpoint
     */
    public WebhookEndpointResponse create(WebhookEndpointRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();

        // Generate HMAC secret if not provided
        String secret = request.getSecret() != null && !request.getSecret().isBlank()
            ? request.getSecret()
            : generateSecret();

        WebhookEndpoint webhook = mapper.toEntity(request);
        webhook.setTenantId(tenantId);
        webhook.setSecret(secret);
        webhook.setIsActive(request.getIsActive() != null ? request.getIsActive() : true);
        webhook.setStatus("ACTIVE");

        // Set default retry config if not provided
        if (webhook.getRetryConfig() == null) {
            webhook.setRetryConfig(Map.of(
                "max_retries", 3,
                "backoff", "exponential"
            ));
        }

        webhook = webhookRepo.save(webhook);
        log.info("Created webhook: id={}, name={}, events={}", webhook.getId(), webhook.getName(), Arrays.toString(webhook.getEvents()));

        return mapper.toResponse(webhook);
    }

    /**
     * Update existing webhook endpoint
     */
    public WebhookEndpointResponse update(Long id, WebhookEndpointRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();

        WebhookEndpoint webhook = webhookRepo.findByIdAndTenantIdAndStatusNot(id, tenantId, "DELETED")
            .orElseThrow(() -> new PlatformException("Webhook not found: " + id));

        mapper.updateEntity(request, webhook);
        webhook = webhookRepo.save(webhook);

        log.info("Updated webhook: id={}, name={}", webhook.getId(), webhook.getName());
        return mapper.toResponse(webhook);
    }

    /**
     * Get webhook by ID
     */
    @Transactional(readOnly = true)
    public WebhookEndpointResponse getById(Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();

        WebhookEndpoint webhook = webhookRepo.findByIdAndTenantIdAndStatusNot(id, tenantId, "DELETED")
            .orElseThrow(() -> new PlatformException("Webhook not found: " + id));

        WebhookEndpointResponse response = mapper.toResponse(webhook);

        // Add delivery statistics
        response.setTotalDeliveries(deliveryRepo.countByWebhookIdAndDeliveryStatus(id, null));
        response.setSuccessfulDeliveries(deliveryRepo.countByWebhookIdAndDeliveryStatus(id, DeliveryStatus.SUCCESS));
        response.setFailedDeliveries(deliveryRepo.countByWebhookIdAndDeliveryStatus(id, DeliveryStatus.FAILED));

        return response;
    }

    /**
     * List all webhooks for current tenant
     */
    @Transactional(readOnly = true)
    public List<WebhookEndpointResponse> listAll() {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        List<WebhookEndpoint> webhooks = webhookRepo.findByTenantIdAndStatusNot(tenantId, "DELETED");
        return webhooks.stream()
            .map(mapper::toResponse)
            .toList();
    }

    /**
     * Delete webhook (soft delete)
     */
    public void delete(Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();

        WebhookEndpoint webhook = webhookRepo.findByIdAndTenantIdAndStatusNot(id, tenantId, "DELETED")
            .orElseThrow(() -> new PlatformException("Webhook not found: " + id));

        webhook.setStatus("DELETED");
        webhookRepo.save(webhook);

        log.info("Deleted webhook: id={}, name={}", webhook.getId(), webhook.getName());
    }

    /**
     * Trigger webhooks for a specific event
     * Called by domain event handlers (e.g., RecordService)
     */
    @Async
    public void triggerWebhooks(String eventType, Long entityId, Map<String, Object> payload) {
        Long tenantId = TenantContext.getTenantIdOrDefault();

        // Find matching webhooks
        List<WebhookEndpoint> webhooks = webhookRepo.findActiveByEventAndEntity(tenantId, eventType, entityId);

        if (webhooks.isEmpty()) {
            log.debug("No webhooks found for event: {} entity: {}", eventType, entityId);
            return;
        }

        log.info("Triggering {} webhooks for event: {} entity: {}", webhooks.size(), eventType, entityId);

        // Trigger each webhook asynchronously
        webhooks.forEach(webhook -> deliverWebhook(webhook, eventType, payload));
    }

    /**
     * Deliver webhook payload to endpoint
     * Handles HMAC signature, HTTP request, and retry logic
     */
    @Async
    public void deliverWebhook(WebhookEndpoint webhook, String eventType, Map<String, Object> payload) {
        // Create delivery record
        WebhookDelivery delivery = WebhookDelivery.builder()
            .tenantId(webhook.getTenantId())
            .webhookId(webhook.getId())
            .eventType(eventType)
            .payload(payload)
            .deliveryStatus(DeliveryStatus.PENDING)
            .attemptCount(0)
            .createdAt(Instant.now())
            .build();

        delivery = deliveryRepo.save(delivery);

        try {
            // Compute HMAC signature
            String signature = computeHmacSignature(webhook.getSecret(), payload);

            // Prepare HTTP headers
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("X-Webhook-Signature", signature);
            headers.set("X-Webhook-Event", eventType);
            headers.set("X-Webhook-ID", webhook.getId().toString());
            headers.set("X-Delivery-ID", delivery.getId().toString());

            // Add custom headers from webhook config
            if (webhook.getHeaders() != null) {
                webhook.getHeaders().forEach(headers::set);
            }

            delivery.setRequestHeaders(webhook.getHeaders());

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(payload, headers);

            // Send HTTP POST request
            long startTime = System.currentTimeMillis();
            ResponseEntity<String> response;
            try {
                response = restTemplate.postForEntity(webhook.getUrl(), request, String.class);
            } catch (HttpClientErrorException ex) {
                // 4xx errors — client error, do NOT retry (bad request, auth failure, etc.)
                long duration = System.currentTimeMillis() - startTime;
                delivery.setResponseStatus(ex.getStatusCode().value());
                delivery.setResponseBody(ex.getResponseBodyAsString());
                delivery.setResponseTimeMs((int) duration);
                delivery.setDeliveryStatus(DeliveryStatus.FAILED);
                delivery.setErrorMessage("Client error: " + ex.getStatusCode());
                delivery.setAttemptCount(delivery.getAttemptCount() + 1);
                deliveryRepo.save(delivery);
                log.warn("Webhook client error (no retry): webhookId={}, deliveryId={}, status={}",
                    webhook.getId(), delivery.getId(), ex.getStatusCode());
                return;
            } catch (HttpServerErrorException ex) {
                // 5xx errors — server error, schedule retry
                long duration = System.currentTimeMillis() - startTime;
                delivery.setResponseStatus(ex.getStatusCode().value());
                delivery.setResponseBody(ex.getResponseBodyAsString());
                delivery.setResponseTimeMs((int) duration);
                delivery.setDeliveryStatus(DeliveryStatus.FAILED);
                delivery.setErrorMessage("Server error: " + ex.getStatusCode());
                delivery.setAttemptCount(delivery.getAttemptCount() + 1);
                scheduleRetry(delivery, webhook.getRetryConfig());
                deliveryRepo.save(delivery);
                log.warn("Webhook server error (will retry): webhookId={}, deliveryId={}, status={}",
                    webhook.getId(), delivery.getId(), ex.getStatusCode());
                return;
            }
            long duration = System.currentTimeMillis() - startTime;

            // Update delivery record with success
            delivery.setResponseStatus(response.getStatusCode().value());
            delivery.setResponseBody(response.getBody());
            delivery.setResponseTimeMs((int) duration);
            delivery.setDeliveryStatus(DeliveryStatus.SUCCESS);
            delivery.setDeliveredAt(Instant.now());
            delivery.setAttemptCount(delivery.getAttemptCount() + 1);

            deliveryRepo.save(delivery);
            log.info("Webhook delivered successfully: webhookId={}, deliveryId={}, status={}, time={}ms",
                webhook.getId(), delivery.getId(), response.getStatusCode(), duration);

        } catch (Exception ex) {
            log.error("Webhook delivery failed: webhookId={}, deliveryId={}, error={}",
                webhook.getId(), delivery.getId(), ex.getMessage());

            delivery.setDeliveryStatus(DeliveryStatus.FAILED);
            delivery.setErrorMessage(ex.getMessage());
            delivery.setAttemptCount(delivery.getAttemptCount() + 1);

            // Schedule retry for network/connection errors
            scheduleRetry(delivery, webhook.getRetryConfig());
            deliveryRepo.save(delivery);
        }
    }

    /**
     * Test webhook with sample payload
     */
    public WebhookDeliveryResponse testWebhook(Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();

        WebhookEndpoint webhook = webhookRepo.findByIdAndTenantIdAndStatusNot(id, tenantId, "DELETED")
            .orElseThrow(() -> new PlatformException("Webhook not found: " + id));

        // Create test payload
        Map<String, Object> testPayload = Map.of(
            "event", "webhook.test",
            "webhook_id", webhook.getId(),
            "webhook_name", webhook.getName(),
            "timestamp", Instant.now().toString(),
            "message", "This is a test webhook delivery"
        );

        // Trigger delivery
        deliverWebhook(webhook, "webhook.test", testPayload);

        // Wait a bit for delivery to complete
        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // Get latest delivery for this webhook
        Page<WebhookDelivery> deliveries = deliveryRepo.findByWebhookIdOrderByCreatedAtDesc(
            id, PageRequest.of(0, 1)
        );

        if (deliveries.isEmpty()) {
            throw new PlatformException("Test delivery not found");
        }

        return mapper.toDeliveryResponse(deliveries.getContent().get(0));
    }

    /**
     * Get delivery history for a webhook
     */
    @Transactional(readOnly = true)
    public Page<WebhookDeliveryResponse> getDeliveries(Long webhookId, int page, int size) {
        Long tenantId = TenantContext.getTenantIdOrDefault();

        // Verify webhook belongs to tenant
        webhookRepo.findByIdAndTenantIdAndStatusNot(webhookId, tenantId, "DELETED")
            .orElseThrow(() -> new PlatformException("Webhook not found: " + webhookId));

        Pageable pageable = PageRequest.of(page, size);
        Page<WebhookDelivery> deliveries = deliveryRepo.findByWebhookIdOrderByCreatedAtDesc(webhookId, pageable);

        return deliveries.map(mapper::toDeliveryResponse);
    }

    /**
     * Scheduled job to retry failed webhooks
     * Runs every 5 minutes
     */
    @Scheduled(cron = "0 */5 * * * *")
    public void retryFailedWebhooks() {
        List<WebhookDelivery> pendingRetries = deliveryRepo.findPendingRetries(
            DeliveryStatus.RETRYING,
            Instant.now()
        );

        if (pendingRetries.isEmpty()) {
            return;
        }

        log.info("Processing {} pending webhook retries", pendingRetries.size());

        pendingRetries.forEach(delivery -> {
            Optional<WebhookEndpoint> webhookOpt = webhookRepo.findById(delivery.getWebhookId());

            if (webhookOpt.isPresent() && webhookOpt.get().getIsActive()) {
                WebhookEndpoint webhook = webhookOpt.get();
                log.info("Retrying webhook delivery: webhookId={}, deliveryId={}, attempt={}",
                    webhook.getId(), delivery.getId(), delivery.getAttemptCount() + 1);

                deliverWebhook(webhook, delivery.getEventType(), delivery.getPayload());
            }
        });
    }

    /**
     * Compute HMAC-SHA256 signature for payload
     */
    private String computeHmacSignature(String secret, Map<String, Object> payload) throws Exception {
        Mac hmacSha256 = Mac.getInstance("HmacSHA256");
        SecretKeySpec secretKey = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        hmacSha256.init(secretKey);

        String jsonPayload = objectMapper.writeValueAsString(payload);
        byte[] hash = hmacSha256.doFinal(jsonPayload.getBytes(StandardCharsets.UTF_8));

        return Base64.getEncoder().encodeToString(hash);
    }

    /**
     * Schedule retry for failed delivery
     * Uses exponential backoff: 2^attempt minutes
     */
    private void scheduleRetry(WebhookDelivery delivery, Map<String, Object> retryConfig) {
        int maxRetries = (int) retryConfig.getOrDefault("max_retries", 3);

        if (delivery.getAttemptCount() < maxRetries) {
            // Exponential backoff: 2^attempt minutes
            int delayMinutes = (int) Math.pow(2, delivery.getAttemptCount());
            delivery.setNextRetryAt(Instant.now().plus(delayMinutes, ChronoUnit.MINUTES));
            delivery.setDeliveryStatus(DeliveryStatus.RETRYING);

            log.info("Scheduled retry: deliveryId={}, attempt={}, delay={}min",
                delivery.getId(), delivery.getAttemptCount() + 1, delayMinutes);
        } else {
            log.warn("Max retries exhausted: deliveryId={}, attempts={}",
                delivery.getId(), delivery.getAttemptCount());
        }
    }

    /**
     * Generate random HMAC secret (64 characters)
     */
    private String generateSecret() {
        SecureRandom random = new SecureRandom();
        byte[] bytes = new byte[32]; // 32 bytes = 64 hex characters
        random.nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }
}
