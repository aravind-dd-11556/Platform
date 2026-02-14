package com.platform.model.entity.webhook;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;

/**
 * Webhook endpoint configuration for external system integration
 * Supports event-driven HTTP callbacks with HMAC signature validation
 */
@Entity
@Table(name = "webhook_endpoint")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WebhookEndpoint {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "url", nullable = false, columnDefinition = "TEXT")
    private String url;

    /**
     * HMAC-SHA256 secret for request signature validation
     * Generated on webhook creation, used to sign payloads
     */
    @Column(name = "secret", length = 500)
    private String secret;

    /**
     * Array of event types this webhook subscribes to
     * Examples: "record.created", "record.updated", "record.deleted"
     */
    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "events", columnDefinition = "text[]")
    private String[] events;

    /**
     * Optional: filter to specific entity
     * If null, receives events for all entities
     */
    @Column(name = "entity_id")
    private Long entityId;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive;

    /**
     * Retry configuration JSON
     * Example: {"max_retries": 3, "backoff": "exponential"}
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "retry_config", columnDefinition = "jsonb")
    private Map<String, Object> retryConfig;

    /**
     * Custom HTTP headers to include in webhook requests
     * Example: {"Authorization": "Bearer token", "X-Custom-Header": "value"}
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "headers", columnDefinition = "jsonb")
    private Map<String, String> headers;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "metadata", columnDefinition = "jsonb")
    private Map<String, Object> metadata;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "created_by")
    private Long createdBy;

    @Column(name = "updated_by")
    private Long updatedBy;

    @Version
    @Column(name = "version", nullable = false)
    private Integer version;

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
        updatedAt = Instant.now();
        if (status == null) {
            status = "ACTIVE";
        }
        if (isActive == null) {
            isActive = true;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}
