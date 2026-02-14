package com.platform.model.entity.infrastructure;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;

/**
 * Stores per-tenant cloud provider configuration for infrastructure layers
 * (Storage, Database, Messaging, Caching)
 */
@Entity
@Table(name = "tenant_infrastructure_config")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TenantInfrastructureConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    @Enumerated(EnumType.STRING)
    @Column(name = "infrastructure_layer", nullable = false, length = 50)
    private InfrastructureLayer infrastructureLayer;

    @Enumerated(EnumType.STRING)
    @Column(name = "provider_type", nullable = false, length = 50)
    private ProviderType providerType;

    /**
     * Provider-specific configuration stored as JSONB
     * Examples:
     * - AWS S3: {"region": "us-east-1", "bucket": "my-bucket"}
     * - GCP: {"region": "us-central1", "bucket": "my-bucket"}
     * - Azure: {"region": "eastus", "container": "my-container", "storageAccount": "myaccount"}
     * - On-Premise: {"basePath": "./data/files"}
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "provider_config", nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> providerConfig;

    @Column(name = "is_active")
    private Boolean isActive = true;

    @Column(name = "is_default")
    private Boolean isDefault = false;

    // Audit fields
    @Column(name = "status", length = 20)
    private String status = "ACTIVE";

    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @Column(name = "created_by")
    private Long createdBy;

    @Column(name = "updated_by")
    private Long updatedBy;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}
