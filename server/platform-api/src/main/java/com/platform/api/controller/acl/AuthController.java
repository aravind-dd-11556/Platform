package com.platform.api.controller.acl;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.acl.*;
import com.platform.security.SecurityUtils;
import com.platform.common.constants.TenantConstants;
import com.platform.service.acl.AuthConfigService;
import com.platform.service.acl.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Login, register, and session management")
public class AuthController {

    private final AuthService authService;
    private final AuthConfigService authConfigService;

    @GetMapping("/config")
    @Operation(summary = "Get available authentication methods")
    public ApiResponse<AuthConfigResponse> getAuthConfig() {
        Long tenantId = TenantConstants.DEFAULT_TENANT_ID;
        return ApiResponse.success(authConfigService.getAuthConfig(tenantId));
    }

    @PostMapping("/login")
    @Operation(summary = "Login with username and password")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request,
                                           HttpServletRequest httpRequest) {
        String ip = httpRequest.getRemoteAddr();
        String ua = httpRequest.getHeader("User-Agent");
        return ApiResponse.success(authService.login(request, ip, ua));
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register a new user")
    public ApiResponse<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.success(authService.register(request));
    }

    @GetMapping("/me")
    @Operation(summary = "Get current user info")
    public ApiResponse<UserResponse> me() {
        Long userId = SecurityUtils.getCurrentUserId();
        Long tenantId = SecurityUtils.getCurrentTenantId();
        return ApiResponse.success(authService.getCurrentUser(userId, tenantId));
    }

    @PostMapping("/mfa/verify")
    @Operation(summary = "Verify MFA code and complete login")
    public ApiResponse<AuthResponse> verifyMfa(@Valid @RequestBody MfaVerifyRequest request) {
        return ApiResponse.success(authService.verifyMfaAndLogin(request.getMfaToken(), request.getCode()));
    }

    @PostMapping("/change-password")
    @Operation(summary = "Change current user's password")
    public ApiResponse<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        Long tenantId = SecurityUtils.getCurrentTenantId();
        authService.changePassword(userId, tenantId, request);
        return ApiResponse.success(null);
    }

    @PostMapping("/refresh")
    @Operation(summary = "Refresh access token using a refresh token")
    public ApiResponse<AuthResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        return ApiResponse.success(authService.refreshAccessToken(request.getRefreshToken()));
    }

    @PostMapping("/logout")
    @Operation(summary = "Logout and revoke refresh tokens")
    public ApiResponse<Void> logout() {
        Long userId = SecurityUtils.getCurrentUserId();
        Long tenantId = SecurityUtils.getCurrentTenantId();
        authService.logout(userId, tenantId);
        return ApiResponse.success(null);
    }
}
