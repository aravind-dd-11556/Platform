package com.platform.model.entity.enterprise;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;

@Entity
@Table(name = "license_usage")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LicenseUsage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    @Column(name = "license_id", nullable = false)
    private Long licenseId;

    @Column(name = "usage_date", nullable = false)
    private LocalDate usageDate;

    @Builder.Default
    @Column(name = "active_users", nullable = false)
    private Integer activeUsers = 0;

    @Builder.Default
    @Column(name = "storage_used_gb", nullable = false, precision = 10, scale = 2)
    private BigDecimal storageUsedGb = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "api_calls", nullable = false)
    private Long apiCalls = 0L;

    @Builder.Default
    @Column(name = "records_created", nullable = false)
    private Integer recordsCreated = 0;

    @Builder.Default
    @Column(name = "records_updated", nullable = false)
    private Integer recordsUpdated = 0;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "metadata", columnDefinition = "jsonb")
    private Map<String, Object> metadata;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        if (this.createdAt == null) this.createdAt = now;
        if (this.updatedAt == null) this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }
}
