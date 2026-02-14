package com.platform.security;

import com.platform.common.constants.TenantConstants;
import com.platform.common.context.TenantContext;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

public final class SecurityUtils {

    private SecurityUtils() {}

    public static Long getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof PlatformAuthenticationToken pat) {
            return pat.getUserId();
        }
        return null;
    }

    public static Long getCurrentTenantId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof PlatformAuthenticationToken pat) {
            return pat.getTenantId();
        }
        return TenantConstants.DEFAULT_TENANT_ID;
    }

    public static String getCurrentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null ? auth.getName() : null;
    }

    public static List<Long> getCurrentRoleIds() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof PlatformAuthenticationToken pat) {
            return pat.getRoleIds();
        }
        return List.of();
    }

    public static boolean hasRole(String role) {
        // System execution mode (e.g., automation rule engine) bypasses all role checks as ADMIN
        if ("ADMIN".equalsIgnoreCase(role) && TenantContext.isSystemExecution()) {
            return true;
        }
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_" + role.toUpperCase()));
    }
}
