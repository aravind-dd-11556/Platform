package com.platform.model.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "acl_entity_access")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AclEntityAccess {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    @Column(name = "entity_id", nullable = false)
    private Long entityId;

    @Column(name = "record_id")
    private Long recordId;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "role_id")
    private Long roleId;

    @Column(name = "team_id")
    private Long teamId;

    @Column(name = "department_id")
    private Long departmentId;

    @Column(name = "permission_id")
    private Long permissionId;

    @Builder.Default
    @Column(name = "access_type", nullable = false, length = 10)
    private String accessType = "ALLOW";

    @Column(columnDefinition = "jsonb", insertable = false, updatable = false)
    private String conditions;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "created_by")
    private Long createdBy;

    @Column(name = "updated_by")
    private Long updatedBy;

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
