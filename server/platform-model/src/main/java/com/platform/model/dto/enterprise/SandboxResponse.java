package com.platform.model.dto.enterprise;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SandboxResponse {
    private Long id;
    private String sandboxType;
    private String sandboxName;
    private String sandboxSlug;
    private Long organizationId;
    private Long sourceTenantId;
    private Boolean isActive;
    private Boolean autoResetEnabled;
    private Integer resetIntervalDays;
    private Instant lastResetAt;
    private Instant expiresAt;
    private Instant createdAt;
    private Instant updatedAt;
}
