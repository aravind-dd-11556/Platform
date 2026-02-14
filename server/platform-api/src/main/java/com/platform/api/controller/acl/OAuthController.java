package com.platform.api.controller.acl;

import com.platform.common.constants.TenantConstants;
import com.platform.common.response.ApiResponse;
import com.platform.model.dto.acl.*;
import com.platform.security.SecurityUtils;
import com.platform.service.acl.OAuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "OAuth", description = "OAuth 2.0 provider configuration and authentication")
@RestController
@RequiredArgsConstructor
public class OAuthController {

    private final OAuthService oAuthService;

    // --- Public endpoints (OAuth login flow) ---

    @GetMapping("/api/v1/auth/oauth/{provider}/authorize")
    public ApiResponse<Map<String, String>> authorize(
            @PathVariable String provider,
            @RequestParam String redirectUri) {
        Long tenantId = TenantConstants.DEFAULT_TENANT_ID;
        String url = oAuthService.getAuthorizationUrl(provider, redirectUri, tenantId);
        return ApiResponse.success(Map.of("authorizationUrl", url));
    }

    @PostMapping("/api/v1/auth/oauth/{provider}/callback")
    public ApiResponse<AuthResponse> callback(
            @PathVariable String provider,
            @Valid @RequestBody OAuthCallbackRequest request) {
        Long tenantId = TenantConstants.DEFAULT_TENANT_ID;
        return ApiResponse.success(oAuthService.handleCallback(provider, request, tenantId));
    }

    // --- Authenticated endpoints (link/unlink) ---

    @PostMapping("/api/v1/oauth/link/{provider}")
    public ApiResponse<Void> linkAccount(
            @PathVariable String provider,
            @Valid @RequestBody OAuthCallbackRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        Long tenantId = SecurityUtils.getCurrentTenantId();
        oAuthService.linkAccount(userId, tenantId, provider, request.getCode(), request.getRedirectUri());
        return ApiResponse.success(null);
    }

    @DeleteMapping("/api/v1/oauth/link/{provider}")
    public ApiResponse<Void> unlinkAccount(@PathVariable String provider) {
        Long userId = SecurityUtils.getCurrentUserId();
        oAuthService.unlinkAccount(userId, provider);
        return ApiResponse.success(null);
    }

    @GetMapping("/api/v1/oauth/linked-accounts")
    public ApiResponse<List<OAuthLinkedAccountResponse>> getLinkedAccounts() {
        Long userId = SecurityUtils.getCurrentUserId();
        return ApiResponse.success(oAuthService.getLinkedAccounts(userId));
    }

    // --- Admin endpoints (provider config) ---

    @GetMapping("/api/v1/admin/oauth-providers")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<OAuthProviderConfigResponse>> listProviders() {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        return ApiResponse.success(oAuthService.listProviders(tenantId));
    }

    @PostMapping("/api/v1/admin/oauth-providers")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<OAuthProviderConfigResponse> createProvider(
            @Valid @RequestBody OAuthProviderConfigRequest request) {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        Long userId = SecurityUtils.getCurrentUserId();
        return ApiResponse.success(oAuthService.createProvider(tenantId, userId, request));
    }

    @PutMapping("/api/v1/admin/oauth-providers/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<OAuthProviderConfigResponse> updateProvider(
            @PathVariable Long id,
            @Valid @RequestBody OAuthProviderConfigRequest request) {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        return ApiResponse.success(oAuthService.updateProvider(id, tenantId, request));
    }

    @DeleteMapping("/api/v1/admin/oauth-providers/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> deleteProvider(@PathVariable Long id) {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        oAuthService.deleteProvider(id, tenantId);
        return ApiResponse.success(null);
    }
}
