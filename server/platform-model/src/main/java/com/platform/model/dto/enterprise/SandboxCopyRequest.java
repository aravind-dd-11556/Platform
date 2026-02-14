package com.platform.model.dto.enterprise;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SandboxCopyRequest {
    private Long sourceTenantId;
    private String sandboxName;
    private String sandboxSlug;
    private String sandboxType;
    private Integer expiresInDays;
}
