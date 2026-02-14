package com.platform.model.dto.enterprise;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PortalResponse {
    private Long id;
    private String portalType;
    private String portalName;
    private String portalSlug;
    private String customDomain;
    private Long organizationId;
    private Map<String, Object> branding;
    private Map<String, Object> authConfig;
    private Map<String, Object> features;
    private Boolean isActive;
    private Instant createdAt;
    private Instant updatedAt;
}
