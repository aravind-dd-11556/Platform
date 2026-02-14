package com.platform.model.entity.webhook;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;

/**
 * Webhook delivery attempt log with retry tracking
 * Records all delivery attempts and their outcomes
 */
@Entity
@Table(name = "webhook_delivery")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WebhookDelivery {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    @Column(name = "webhook_id", nullable = false)
    private Long webhookId;

    @Column(name = "event_type", nullable = false, length = 100)
    private String eventType;

    /**
     * JSON payload sent to webhook endpoint
     * Contains event data and metadata
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload", nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> payload;

    /**
     * HTTP headers sent with request (including X-Webhook-Signature)
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "request_headers", columnDefinition = "jsonb")
    private Map<String, String> requestHeaders;

    /**
     * HTTP status code from webhook endpoint response
     */
    @Column(name = "response_status")
    private Integer responseStatus;

    /**
     * Response body from webhook endpoint
     */
    @Column(name = "response_body", columnDefinition = "TEXT")
    private String responseBody;

    /**
     * Time taken for HTTP request in milliseconds
     */
    @Column(name = "response_time_ms")
    private Integer responseTimeMs;

    /**
     * Current delivery status
     * PENDING: awaiting first attempt
     * SUCCESS: delivered successfully
     * FAILED: all retries exhausted
     * RETRYING: failed, will retry
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "delivery_status", nullable = false, length = 50)
    private DeliveryStatus deliveryStatus;

    /**
     * Number of delivery attempts made
     * Incremented on each retry
     */
    @Column(name = "attempt_count", nullable = false)
    private Integer attemptCount;

    /**
     * Timestamp for next retry attempt
     * Calculated using exponential backoff: 2^attempt minutes
     */
    @Column(name = "next_retry_at")
    private Instant nextRetryAt;

    /**
     * Error message if delivery failed
     */
    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    /**
     * Timestamp when successfully delivered
     */
    @Column(name = "delivered_at")
    private Instant deliveredAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
        if (attemptCount == null) {
            attemptCount = 0;
        }
        if (deliveryStatus == null) {
            deliveryStatus = DeliveryStatus.PENDING;
        }
    }

    public enum DeliveryStatus {
        PENDING,
        SUCCESS,
        FAILED,
        RETRYING
    }
}
