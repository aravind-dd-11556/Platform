package com.platform.model.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "cross_org_access")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CrossOrgAccess {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    @Column(name = "source_org_id", nullable = false)
    private Long sourceOrgId;

    @Column(name = "target_org_id", nullable = false)
    private Long targetOrgId;

    @Builder.Default
    @Column(name = "access_level", nullable = false, length = 50)
    private String accessLevel = "READ";

    @Column(name = "granted_by", nullable = false)
    private Long grantedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Builder.Default
    @Column(length = 20, nullable = false)
    private String status = "ACTIVE";

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
    }
}
