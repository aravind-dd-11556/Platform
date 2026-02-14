package com.platform.model.dto.enterprise;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SandboxCreateRequest {
    private String sandboxType; // DEVELOPMENT, TESTING, STAGING, DEMO
    private String sandboxName;
    private String sandboxSlug;
    private Long organizationId;
    private Boolean autoResetEnabled;
    private Integer resetIntervalDays;
    private Integer expiresInDays;
}
