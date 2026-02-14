package com.platform.model.dto.acl;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SamlConfigResponse {

    private Long id;
    private boolean enabled;
    private String entityId;
    private String idpEntityId;
    private String idpSsoUrl;
    private boolean hasIdpCertificate;
    private String nameIdFormat;
    private Map<String, String> attributeMapping;
    private boolean autoProvisionUsers;
    private Long defaultRoleId;
    private String createdAt;
}
