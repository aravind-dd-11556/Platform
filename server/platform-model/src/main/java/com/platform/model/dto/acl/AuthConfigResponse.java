package com.platform.model.dto.acl;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthConfigResponse {

    @Builder.Default
    private boolean passwordEnabled = true;

    @Builder.Default
    private boolean mfaAvailable = true;

    private List<String> oauthProviders;
    private boolean samlEnabled;
    private boolean ldapEnabled;
}
