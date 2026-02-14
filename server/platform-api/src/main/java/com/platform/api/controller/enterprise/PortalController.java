package com.platform.api.controller.enterprise;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.enterprise.*;
import com.platform.model.entity.enterprise.Portal;
import com.platform.model.entity.enterprise.PortalFeatureAccess;
import com.platform.model.entity.enterprise.PortalUser;
import com.platform.service.enterprise.PortalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/portals")
@RequiredArgsConstructor
@Tag(name = "Portals", description = "Portal management for multi-portal access")
public class PortalController {

    private final PortalService portalService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create a new portal")
    public ApiResponse<PortalResponse> create(@RequestBody PortalCreateRequest request) {
        Portal portal = portalService.createPortal(
                request.getPortalType(),
                request.getPortalName(),
                request.getPortalSlug(),
                request.getCustomDomain(),
                request.getOrganizationId(),
                request.getBranding(),
                request.getAuthConfig(),
                request.getFeatures()
        );
        return ApiResponse.success(toPortalResponse(portal));
    }

    @GetMapping
    @Operation(summary = "List all portals")
    public ApiResponse<List<PortalResponse>> findAll() {
        return ApiResponse.success(portalService.listAll().stream()
                .map(this::toPortalResponse)
                .collect(Collectors.toList()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get portal by ID")
    public ApiResponse<PortalResponse> findById(@PathVariable Long id) {
        return ApiResponse.success(toPortalResponse(portalService.getById(id)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update portal")
    public ApiResponse<PortalResponse> update(@PathVariable Long id, @RequestBody PortalUpdateRequest request) {
        Portal portal = portalService.updatePortal(
                id,
                request.getPortalName(),
                request.getCustomDomain(),
                request.getBranding(),
                request.getAuthConfig(),
                request.getFeatures()
        );
        return ApiResponse.success(toPortalResponse(portal));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete portal")
    public void delete(@PathVariable Long id) {
        portalService.deletePortal(id);
    }

    // User access management
    @PostMapping("/{portalId}/users")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Grant user access to portal")
    public ApiResponse<PortalUserResponse> grantAccess(
            @PathVariable Long portalId,
            @RequestBody PortalUserRequest request) {
        PortalUser portalUser = portalService.grantUserAccess(portalId, request.getUserId(), request.getAccessLevel());
        return ApiResponse.success(toPortalUserResponse(portalUser));
    }

    @DeleteMapping("/{portalId}/users/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Revoke user access from portal")
    public void revokeAccess(@PathVariable Long portalId, @PathVariable Long userId) {
        portalService.revokeUserAccess(portalId, userId);
    }

    @GetMapping("/{portalId}/users")
    @Operation(summary = "List all users with access to portal")
    public ApiResponse<List<PortalUserResponse>> listUsers(@PathVariable Long portalId) {
        return ApiResponse.success(portalService.listPortalUsers(portalId).stream()
                .map(this::toPortalUserResponse)
                .collect(Collectors.toList()));
    }

    // Feature management
    @PostMapping("/{portalId}/features")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Enable feature for portal")
    public ApiResponse<PortalFeatureResponse> enableFeature(
            @PathVariable Long portalId,
            @RequestBody PortalFeatureRequest request) {
        PortalFeatureAccess feature = portalService.enableFeature(portalId, request.getFeatureCode());
        return ApiResponse.success(toPortalFeatureResponse(feature));
    }

    @DeleteMapping("/{portalId}/features/{featureCode}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Disable feature for portal")
    public void disableFeature(@PathVariable Long portalId, @PathVariable String featureCode) {
        portalService.disableFeature(portalId, featureCode);
    }

    @GetMapping("/{portalId}/features")
    @Operation(summary = "List all features for portal")
    public ApiResponse<List<PortalFeatureResponse>> listFeatures(@PathVariable Long portalId) {
        return ApiResponse.success(portalService.listPortalFeatures(portalId).stream()
                .map(this::toPortalFeatureResponse)
                .collect(Collectors.toList()));
    }

    // Helper methods
    private PortalResponse toPortalResponse(Portal portal) {
        PortalResponse response = new PortalResponse();
        response.setId(portal.getId());
        response.setPortalType(portal.getPortalType().name());
        response.setPortalName(portal.getPortalName());
        response.setPortalSlug(portal.getPortalSlug());
        response.setCustomDomain(portal.getCustomDomain());
        response.setOrganizationId(portal.getOrganizationId());
        response.setBranding(portal.getBranding());
        response.setAuthConfig(portal.getAuthConfig());
        response.setFeatures(portal.getFeatures());
        response.setIsActive(portal.getIsActive());
        response.setCreatedAt(portal.getCreatedAt());
        response.setUpdatedAt(portal.getUpdatedAt());
        return response;
    }

    private PortalUserResponse toPortalUserResponse(PortalUser portalUser) {
        PortalUserResponse response = new PortalUserResponse();
        response.setId(portalUser.getId());
        response.setPortalId(portalUser.getPortalId());
        response.setUserId(portalUser.getUserId());
        response.setUsername("User-" + portalUser.getUserId()); // TODO: Fetch actual username
        response.setAccessLevel(portalUser.getAccessLevel());
        response.setGrantedAt(portalUser.getGrantedAt());
        response.setLastAccessedAt(portalUser.getLastAccessedAt());
        return response;
    }

    private PortalFeatureResponse toPortalFeatureResponse(PortalFeatureAccess feature) {
        PortalFeatureResponse response = new PortalFeatureResponse();
        response.setId(feature.getId());
        response.setPortalId(feature.getPortalId());
        response.setFeatureCode(feature.getFeatureCode());
        response.setIsEnabled(feature.getIsEnabled());
        return response;
    }
}
