package com.platform.model.dto.acl;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OAuthProviderConfigRequest {

    @NotBlank(message = "Provider name is required")
    private String providerName;

    @NotBlank(message = "Client ID is required")
    private String clientId;

    @NotBlank(message = "Client secret is required")
    private String clientSecret;

    private boolean enabled = true;

    private String scopes;

    private Map<String, Object> extraConfig;
}
