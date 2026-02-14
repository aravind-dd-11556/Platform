package com.platform.model.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "user_organization")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserOrganization {

    @EmbeddedId
    private UserOrganizationId id;

    @Column(name = "site_id")
    private Long siteId;

    @Builder.Default
    @Column(name = "role_in_org", length = 50)
    private String roleInOrg = "MEMBER";

    @Builder.Default
    @Column(name = "assigned_at", nullable = false)
    private Instant assignedAt = Instant.now();
}
