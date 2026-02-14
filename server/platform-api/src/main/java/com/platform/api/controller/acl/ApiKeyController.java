package com.platform.api.controller.acl;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.acl.ApiKeyCreateRequest;
import com.platform.model.dto.acl.ApiKeyResponse;
import com.platform.security.SecurityUtils;
import com.platform.service.acl.ApiKeyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "API Keys", description = "API key management for programmatic access")
@RestController
@RequiredArgsConstructor
public class ApiKeyController {

    private final ApiKeyService apiKeyService;

    @PostMapping("/api/v1/api-keys")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ApiKeyResponse> create(@Valid @RequestBody ApiKeyCreateRequest request) {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        Long userId = SecurityUtils.getCurrentUserId();
        return ApiResponse.success(apiKeyService.create(tenantId, userId, request));
    }

    @GetMapping("/api/v1/api-keys")
    public ApiResponse<List<ApiKeyResponse>> listMine() {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        Long userId = SecurityUtils.getCurrentUserId();
        return ApiResponse.success(apiKeyService.listByUser(tenantId, userId));
    }

    @GetMapping("/api/v1/api-keys/{id}")
    public ApiResponse<ApiKeyResponse> getById(@PathVariable Long id) {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        return ApiResponse.success(apiKeyService.getById(id, tenantId));
    }

    @DeleteMapping("/api/v1/api-keys/{id}")
    public ApiResponse<Void> revoke(@PathVariable Long id) {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        Long userId = SecurityUtils.getCurrentUserId();
        apiKeyService.revoke(id, tenantId, userId);
        return ApiResponse.success(null);
    }

    @GetMapping("/api/v1/admin/api-keys")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<ApiKeyResponse>> listAll() {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        return ApiResponse.success(apiKeyService.listAll(tenantId));
    }

    @DeleteMapping("/api/v1/admin/api-keys/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> adminRevoke(@PathVariable Long id) {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        apiKeyService.adminRevoke(id, tenantId);
        return ApiResponse.success(null);
    }
}
