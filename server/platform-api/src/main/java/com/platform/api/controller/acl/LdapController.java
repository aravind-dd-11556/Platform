package com.platform.api.controller.acl;

import com.platform.common.constants.TenantConstants;
import com.platform.common.response.ApiResponse;
import com.platform.model.dto.acl.*;
import com.platform.security.SecurityUtils;
import com.platform.service.acl.LdapAuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "LDAP", description = "LDAP/Active Directory integration")
@RestController
@RequiredArgsConstructor
public class LdapController {

    private final LdapAuthService ldapAuthService;

    // --- Public endpoint ---

    @PostMapping("/api/v1/auth/ldap/login")
    public ApiResponse<AuthResponse> ldapLogin(@Valid @RequestBody LdapLoginRequest request) {
        Long tenantId = TenantConstants.DEFAULT_TENANT_ID;
        return ApiResponse.success(ldapAuthService.authenticate(tenantId, request));
    }

    // --- Admin endpoints ---

    @GetMapping("/api/v1/admin/ldap-config")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<LdapConfigResponse> getConfig() {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        return ApiResponse.success(ldapAuthService.getConfig(tenantId));
    }

    @PutMapping("/api/v1/admin/ldap-config")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<LdapConfigResponse> updateConfig(@Valid @RequestBody LdapConfigRequest request) {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        Long userId = SecurityUtils.getCurrentUserId();
        return ApiResponse.success(ldapAuthService.saveConfig(tenantId, userId, request));
    }

    @PostMapping("/api/v1/admin/ldap-config/test")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Map<String, String>> testConnection() {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        String result = ldapAuthService.testConnection(tenantId);
        return ApiResponse.success(Map.of("result", result));
    }

    @PostMapping("/api/v1/admin/ldap-config/sync")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Map<String, Integer>> syncUsers() {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        int count = ldapAuthService.syncUsers(tenantId);
        return ApiResponse.success(Map.of("usersSynced", count));
    }
}
