package com.platform.model.dto.acl;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SamlConfigRequest {

    private boolean enabled;

    @NotBlank(message = "Entity ID is required")
    private String entityId;

    private String idpEntityId;
    private String idpSsoUrl;
    private String idpCertificate;
    private String spPrivateKey;
    private String spCertificate;
    private String nameIdFormat;
    private Map<String, String> attributeMapping;
    private boolean autoProvisionUsers = true;
    private Long defaultRoleId;
}
