package com.platform.model.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "audit_retention_policy")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditRetentionPolicy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, unique = true)
    private Long tenantId;

    @Builder.Default
    @Column(name = "audit_log_days", nullable = false)
    private Integer auditLogDays = 365;

    @Builder.Default
    @Column(name = "event_log_days", nullable = false)
    private Integer eventLogDays = 90;

    @Builder.Default
    @Column(name = "login_log_days", nullable = false)
    private Integer loginLogDays = 180;

    @Builder.Default
    @Column(name = "doc_log_days", nullable = false)
    private Integer docLogDays = 365;

    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }
}
