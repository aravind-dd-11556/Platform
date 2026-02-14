package com.platform.model.dto.enterprise;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PortalCreateRequest {
    private String portalType; // CUSTOMER, PARTNER, ADMIN, DEVELOPER, VENDOR
    private String portalName;
    private String portalSlug;
    private String customDomain;
    private Long organizationId;
    private Map<String, Object> branding;
    private Map<String, Object> authConfig;
    private Map<String, Object> features;
}
