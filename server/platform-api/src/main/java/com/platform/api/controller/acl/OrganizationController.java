package com.platform.api.controller.acl;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.acl.*;
import com.platform.security.SecurityUtils;
import com.platform.service.acl.OrganizationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Organizations", description = "Organization and site management")
@RestController
@RequiredArgsConstructor
public class OrganizationController {

    private final OrganizationService organizationService;

    // --- Organizations ---

    @GetMapping("/api/v1/organizations")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<OrganizationResponse>> list() {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        return ApiResponse.success(organizationService.listOrganizations(tenantId));
    }

    @GetMapping("/api/v1/organizations/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<OrganizationResponse> get(@PathVariable Long id) {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        return ApiResponse.success(organizationService.getOrganization(id, tenantId));
    }

    @PostMapping("/api/v1/organizations")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<OrganizationResponse> create(@Valid @RequestBody OrganizationRequest request) {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        Long userId = SecurityUtils.getCurrentUserId();
        return ApiResponse.success(organizationService.createOrganization(tenantId, userId, request));
    }

    @PutMapping("/api/v1/organizations/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<OrganizationResponse> update(@PathVariable Long id,
                                                     @Valid @RequestBody OrganizationRequest request) {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        Long userId = SecurityUtils.getCurrentUserId();
        return ApiResponse.success(organizationService.updateOrganization(id, tenantId, userId, request));
    }

    @DeleteMapping("/api/v1/organizations/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        organizationService.deleteOrganization(id, tenantId);
        return ApiResponse.success(null);
    }

    // --- Members ---

    @GetMapping("/api/v1/organizations/{orgId}/members")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<OrgMemberResponse>> listMembers(@PathVariable Long orgId) {
        return ApiResponse.success(organizationService.listMembers(orgId));
    }

    @PostMapping("/api/v1/organizations/{orgId}/members")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<OrgMemberResponse> addMember(@PathVariable Long orgId,
                                                     @Valid @RequestBody OrgMemberRequest request) {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        return ApiResponse.success(organizationService.addMember(orgId, tenantId, request));
    }

    @DeleteMapping("/api/v1/organizations/{orgId}/members/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> removeMember(@PathVariable Long orgId, @PathVariable Long userId) {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        organizationService.removeMember(orgId, userId, tenantId);
        return ApiResponse.success(null);
    }

    // --- Cross-Org Access ---

    @GetMapping("/api/v1/cross-org-access")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<CrossOrgAccessResponse>> listCrossOrgAccess() {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        return ApiResponse.success(organizationService.listCrossOrgAccess(tenantId));
    }

    @PostMapping("/api/v1/cross-org-access")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CrossOrgAccessResponse> createCrossOrgAccess(
            @Valid @RequestBody CrossOrgAccessRequest request) {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        Long userId = SecurityUtils.getCurrentUserId();
        return ApiResponse.success(organizationService.createCrossOrgAccess(tenantId, userId, request));
    }

    @DeleteMapping("/api/v1/cross-org-access/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> deleteCrossOrgAccess(@PathVariable Long id) {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        organizationService.deleteCrossOrgAccess(id, tenantId);
        return ApiResponse.success(null);
    }
}
