package com.platform.model.dto.webhook;

import lombok.Data;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Response DTO for webhook endpoint
 */
@Data
public class WebhookEndpointResponse {

    private Long id;
    private String name;
    private String url;

    /**
     * Masked secret for security
     * Only shows first 8 characters
     */
    private String secretPreview;

    private List<String> events;
    private Long entityId;
    private String entityName;
    private Boolean isActive;
    private Map<String, String> headers;
    private Map<String, Object> metadata;

    /**
     * Delivery statistics
     */
    private Long totalDeliveries;
    private Long successfulDeliveries;
    private Long failedDeliveries;
    private Instant lastDeliveryAt;

    private Instant createdAt;
    private Instant updatedAt;
    private Long createdBy;
    private Long updatedBy;
    private String status;
}
