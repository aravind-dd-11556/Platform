package com.platform.security;

import lombok.Getter;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;

import java.util.Collection;
import java.util.List;

@Getter
public class PlatformAuthenticationToken extends UsernamePasswordAuthenticationToken {

    private final Long userId;
    private final Long tenantId;
    private final List<Long> roleIds;

    public PlatformAuthenticationToken(Object principal, Object credentials,
                                       Collection<? extends GrantedAuthority> authorities,
                                       Long userId, Long tenantId, List<Long> roleIds) {
        super(principal, credentials, authorities);
        this.userId = userId;
        this.tenantId = tenantId;
        this.roleIds = roleIds != null ? roleIds : List.of();
    }
}
