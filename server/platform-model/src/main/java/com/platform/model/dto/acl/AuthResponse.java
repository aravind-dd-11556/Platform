package com.platform.model.dto.acl;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {

    private String token;

    @Builder.Default
    private String tokenType = "Bearer";

    private long expiresIn;

    private UserResponse user;

    @Builder.Default
    private boolean mfaRequired = false;

    private String refreshToken;

    @Builder.Default
    private boolean passwordExpired = false;

    private long sessionExpiresIn;
}
