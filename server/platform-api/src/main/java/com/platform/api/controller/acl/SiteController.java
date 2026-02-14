package com.platform.api.controller.acl;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.acl.SiteRequest;
import com.platform.model.dto.acl.SiteResponse;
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
public class SiteController {

    private final OrganizationService organizationService;

    @GetMapping("/api/v1/organizations/{orgId}/sites")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<SiteResponse>> list(@PathVariable Long orgId) {
        return ApiResponse.success(organizationService.listSites(orgId));
    }

    @PostMapping("/api/v1/organizations/{orgId}/sites")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<SiteResponse> create(@PathVariable Long orgId,
                                             @Valid @RequestBody SiteRequest request) {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        Long userId = SecurityUtils.getCurrentUserId();
        return ApiResponse.success(organizationService.createSite(orgId, tenantId, userId, request));
    }

    @PutMapping("/api/v1/organizations/{orgId}/sites/{siteId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<SiteResponse> update(@PathVariable Long orgId, @PathVariable Long siteId,
                                             @Valid @RequestBody SiteRequest request) {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        Long userId = SecurityUtils.getCurrentUserId();
        return ApiResponse.success(organizationService.updateSite(orgId, siteId, tenantId, userId, request));
    }

    @DeleteMapping("/api/v1/organizations/{orgId}/sites/{siteId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> delete(@PathVariable Long orgId, @PathVariable Long siteId) {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        organizationService.deleteSite(orgId, siteId, tenantId);
        return ApiResponse.success(null);
    }
}
