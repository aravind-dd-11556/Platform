package com.platform.model.dto.enterprise;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PortalUpdateRequest {
    private String portalName;
    private String customDomain;
    private Map<String, Object> branding;
    private Map<String, Object> authConfig;
    private Map<String, Object> features;
}
