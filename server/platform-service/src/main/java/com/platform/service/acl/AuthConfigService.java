package com.platform.service.acl;

import com.platform.model.dto.acl.AuthConfigResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthConfigService {

    private final OAuthService oAuthService;
    private final SamlService samlService;
    private final LdapAuthService ldapAuthService;

    public AuthConfigResponse getAuthConfig(Long tenantId) {
        return AuthConfigResponse.builder()
                .passwordEnabled(true)
                .mfaAvailable(true)
                .oauthProviders(oAuthService.listEnabledProviderNames(tenantId))
                .samlEnabled(samlService.isEnabled(tenantId))
                .ldapEnabled(ldapAuthService.isEnabled(tenantId))
                .build();
    }
}
