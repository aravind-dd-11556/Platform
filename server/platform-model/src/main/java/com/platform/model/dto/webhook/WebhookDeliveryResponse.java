package com.platform.model.dto.webhook;

import lombok.Data;

import java.time.Instant;
import java.util.Map;

/**
 * Response DTO for webhook delivery attempt
 */
@Data
public class WebhookDeliveryResponse {

    private Long id;
    private Long webhookId;
    private String webhookName;
    private String eventType;
    private Map<String, Object> payload;
    private Integer responseStatus;
    private String responseBody;
    private Integer responseTimeMs;
    private String deliveryStatus; // PENDING, SUCCESS, FAILED, RETRYING
    private Integer attemptCount;
    private Instant nextRetryAt;
    private String errorMessage;
    private Instant deliveredAt;
    private Instant createdAt;
}
