package com.platform.api.controller.acl;

import com.platform.common.constants.TenantConstants;
import com.platform.common.response.ApiResponse;
import com.platform.model.dto.acl.AuthResponse;
import com.platform.model.dto.acl.SamlConfigRequest;
import com.platform.model.dto.acl.SamlConfigResponse;
import com.platform.security.SecurityUtils;
import com.platform.service.acl.SamlService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "SAML", description = "SAML SSO configuration and authentication")
@RestController
@RequiredArgsConstructor
public class SamlController {

    private final SamlService samlService;

    // --- Public endpoints ---

    @GetMapping(value = "/api/v1/auth/saml/metadata", produces = MediaType.APPLICATION_XML_VALUE)
    public String metadata() {
        Long tenantId = TenantConstants.DEFAULT_TENANT_ID;
        return samlService.generateSpMetadata(tenantId);
    }

    @GetMapping("/api/v1/auth/saml/login")
    public ApiResponse<Map<String, String>> login() {
        Long tenantId = TenantConstants.DEFAULT_TENANT_ID;
        String url = samlService.getSamlLoginUrl(tenantId);
        return ApiResponse.success(Map.of("loginUrl", url));
    }

    @PostMapping("/api/v1/auth/saml/acs")
    public ApiResponse<AuthResponse> assertionConsumerService(@RequestParam("SAMLResponse") String samlResponse) {
        Long tenantId = TenantConstants.DEFAULT_TENANT_ID;
        return ApiResponse.success(samlService.handleAcsResponse(tenantId, samlResponse));
    }

    // --- Admin endpoints ---

    @GetMapping("/api/v1/admin/saml-config")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<SamlConfigResponse> getConfig() {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        return ApiResponse.success(samlService.getConfig(tenantId));
    }

    @PutMapping("/api/v1/admin/saml-config")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<SamlConfigResponse> updateConfig(@Valid @RequestBody SamlConfigRequest request) {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        Long userId = SecurityUtils.getCurrentUserId();
        return ApiResponse.success(samlService.saveConfig(tenantId, userId, request));
    }
}
