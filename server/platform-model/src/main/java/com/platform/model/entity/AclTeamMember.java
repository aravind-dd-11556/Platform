package com.platform.model.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "acl_team_member")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AclTeamMember {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    @Column(name = "team_id", nullable = false)
    private Long teamId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Builder.Default
    @Column(name = "role_in_team", length = 30)
    private String roleInTeam = "MEMBER";

    @Column(name = "joined_at", nullable = false, updatable = false)
    private Instant joinedAt;

    @Column(name = "added_by")
    private Long addedBy;

    @PrePersist
    protected void onCreate() {
        this.joinedAt = Instant.now();
    }
}
