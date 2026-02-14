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
public class OAuthProviderConfigResponse {

    private Long id;
    private String providerName;
    private String clientId;
    private boolean enabled;
    private String scopes;
    private Map<String, Object> extraConfig;
    private String createdAt;
}
