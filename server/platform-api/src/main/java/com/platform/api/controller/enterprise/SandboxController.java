package com.platform.api.controller.enterprise;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.enterprise.*;
import com.platform.model.entity.enterprise.Sandbox;
import com.platform.model.entity.enterprise.SandboxPromotion;
import com.platform.service.enterprise.SandboxService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/sandboxes")
@RequiredArgsConstructor
@Tag(name = "Sandboxes", description = "Sandbox environment management")
public class SandboxController {

    private final SandboxService sandboxService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create a new sandbox")
    public ApiResponse<SandboxResponse> create(@RequestBody SandboxCreateRequest request) {
        Sandbox sandbox = sandboxService.createSandbox(
                request.getSandboxType(),
                request.getSandboxName(),
                request.getSandboxSlug(),
                request.getOrganizationId(),
                request.getAutoResetEnabled(),
                request.getResetIntervalDays(),
                request.getExpiresInDays()
        );
        return ApiResponse.success(toSandboxResponse(sandbox));
    }

    @GetMapping
    @Operation(summary = "List all sandboxes")
    public ApiResponse<List<SandboxResponse>> findAll() {
        return ApiResponse.success(sandboxService.listAll().stream()
                .map(this::toSandboxResponse)
                .collect(Collectors.toList()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get sandbox by ID")
    public ApiResponse<SandboxResponse> findById(@PathVariable Long id) {
        return ApiResponse.success(toSandboxResponse(sandboxService.getById(id)));
    }

    // TODO: Implement update method in SandboxService
    // @PutMapping("/{id}")
    // @PreAuthorize("hasRole('ADMIN')")
    // @Operation(summary = "Update sandbox")
    // public ApiResponse<SandboxResponse> update(@PathVariable Long id, @RequestBody SandboxUpdateRequest request) {
    //     // Service method not yet implemented
    //     return ApiResponse.success(null);
    // }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete sandbox")
    public void delete(@PathVariable Long id) {
        sandboxService.deleteSandbox(id);
    }

    @PostMapping("/{id}/copy")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Copy data from a tenant to sandbox")
    public ApiResponse<SandboxResponse> copy(
            @PathVariable Long id,
            @RequestBody SandboxCopyRequest request) {
        Sandbox sandbox = sandboxService.copySandboxFromTenant(
                request.getSourceTenantId(),
                request.getSandboxName(),
                request.getSandboxSlug(),
                request.getSandboxType()
        );
        return ApiResponse.success(toSandboxResponse(sandbox));
    }

    @PostMapping("/{id}/seed")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Seed sandbox with sample data")
    public ApiResponse<Void> seed(@PathVariable Long id, @RequestBody SandboxSeedRequest request) {
        sandboxService.seedSandbox(id, request.getSeedType());
        return ApiResponse.success(null);
    }

    @PostMapping("/{id}/reset")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Reset sandbox to initial state")
    public ApiResponse<Void> reset(@PathVariable Long id) {
        sandboxService.resetSandbox(id);
        return ApiResponse.success(null);
    }

    @PostMapping("/{id}/switch")
    @Operation(summary = "Switch context to sandbox")
    public ApiResponse<Void> switchToSandbox(@PathVariable Long id) {
        sandboxService.switchToSandbox(id);
        return ApiResponse.success(null);
    }

    @PostMapping("/switch-to-production")
    @Operation(summary = "Switch context back to production")
    public ApiResponse<Void> switchToProduction() {
        sandboxService.switchToProduction();
        return ApiResponse.success(null);
    }

    @PostMapping("/{id}/promote")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Promote sandbox data to production")
    public ApiResponse<SandboxPromotionResponse> promote(
            @PathVariable Long id,
            @RequestBody SandboxPromotionRequest request) {
        SandboxPromotion promotion = sandboxService.promoteSandbox(
                id,
                request.getTargetTenantId(),
                request.getPromotionType(),
                request.getEntitiesPromoted(),
                request.getEntityNames()
        );
        return ApiResponse.success(toSandboxPromotionResponse(promotion));
    }

    @GetMapping("/{id}/promotions")
    @Operation(summary = "Get promotion history for sandbox")
    public ApiResponse<List<SandboxPromotionResponse>> getPromotionHistory(@PathVariable Long id) {
        return ApiResponse.success(sandboxService.getPromotionHistory(id).stream()
                .map(this::toSandboxPromotionResponse)
                .collect(Collectors.toList()));
    }

    @GetMapping("/{id}/config")
    @Operation(summary = "Get all config for sandbox")
    public ApiResponse<Map<String, String>> getConfig(@PathVariable Long id) {
        Map<String, String> configMap = sandboxService.getAllConfig(id).stream()
                .collect(Collectors.toMap(
                        com.platform.model.entity.enterprise.SandboxConfig::getConfigKey,
                        com.platform.model.entity.enterprise.SandboxConfig::getConfigValue
                ));
        return ApiResponse.success(configMap);
    }

    @PutMapping("/{id}/config/{key}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Set config value for sandbox")
    public ApiResponse<Void> setConfig(
            @PathVariable Long id,
            @PathVariable String key,
            @RequestBody SandboxConfigRequest request) {
        sandboxService.setConfig(id, key, request.getConfigValue());
        return ApiResponse.success(null);
    }

    // Helper methods
    private SandboxResponse toSandboxResponse(Sandbox sandbox) {
        SandboxResponse response = new SandboxResponse();
        response.setId(sandbox.getId());
        response.setSandboxType(sandbox.getSandboxType().name());
        response.setSandboxName(sandbox.getSandboxName());
        response.setSandboxSlug(sandbox.getSandboxSlug());
        response.setOrganizationId(sandbox.getOrganizationId());
        response.setSourceTenantId(sandbox.getSourceTenantId());
        response.setIsActive(sandbox.getIsActive());
        response.setAutoResetEnabled(sandbox.getAutoResetEnabled());
        response.setResetIntervalDays(sandbox.getResetIntervalDays());
        response.setLastResetAt(sandbox.getLastResetAt());
        response.setExpiresAt(sandbox.getExpiresAt());
        response.setCreatedAt(sandbox.getCreatedAt());
        response.setUpdatedAt(sandbox.getUpdatedAt());
        return response;
    }

    private SandboxPromotionResponse toSandboxPromotionResponse(SandboxPromotion promotion) {
        SandboxPromotionResponse response = new SandboxPromotionResponse();
        response.setId(promotion.getId());
        response.setSandboxId(promotion.getSandboxId());
        response.setTargetTenantId(promotion.getTargetTenantId());
        response.setPromotionType(promotion.getPromotionType().name());
        response.setEntitiesPromoted(promotion.getEntitiesPromoted());
        response.setRecordsPromoted(promotion.getRecordsPromoted());
        response.setPromotionStatus(promotion.getPromotionStatus().name());
        response.setErrorMessage(promotion.getErrorMessage());
        response.setStartedAt(promotion.getStartedAt());
        response.setCompletedAt(promotion.getCompletedAt());
        return response;
    }
}
