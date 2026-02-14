package com.platform.model.dto.enterprise;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PortalFeatureResponse {
    private Long id;
    private Long portalId;
    private String featureCode;
    private Boolean isEnabled;
}
