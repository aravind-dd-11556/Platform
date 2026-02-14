package com.platform.api.controller.infrastructure;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.infrastructure.InfrastructureConfigRequest;
import com.platform.model.dto.infrastructure.InfrastructureConfigResponse;
import com.platform.model.entity.infrastructure.InfrastructureLayer;
import com.platform.service.infrastructure.InfrastructureConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST API for managing multi-cloud infrastructure configurations
 * Requires ADMIN role
 */
@Tag(name = "Infrastructure", description = "Multi-cloud infrastructure configuration management")
@RestController
@RequestMapping("/api/v1/infrastructure/config")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearer-jwt")
@PreAuthorize("hasRole('ADMIN')")
public class InfrastructureConfigController {

    private final InfrastructureConfigService configService;

    @Operation(
        summary = "Create infrastructure configuration",
        description = "Configure cloud provider for storage, database, messaging, or caching layer. " +
            "Requires appropriate license feature flag for cloud providers (AWS, GCP, Azure). " +
            "Credentials are encrypted before storage."
    )
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<InfrastructureConfigResponse> create(
        @Valid @RequestBody InfrastructureConfigRequest request
    ) {
        InfrastructureConfigResponse response = configService.createConfig(request);
        return ApiResponse.success(response);
    }

    @Operation(
        summary = "List all infrastructure configurations",
        description = "Get all infrastructure configurations for current tenant. " +
            "Sensitive credentials are masked in the response."
    )
    @GetMapping
    public ApiResponse<List<InfrastructureConfigResponse>> listAll() {
        List<InfrastructureConfigResponse> configs = configService.listAll();
        return ApiResponse.success(configs);
    }

    @Operation(
        summary = "List configurations by layer",
        description = "Get configurations for a specific infrastructure layer (STORAGE, DATABASE, MESSAGING, CACHING)"
    )
    @GetMapping("/layer/{layer}")
    public ApiResponse<List<InfrastructureConfigResponse>> listByLayer(
        @Parameter(description = "Infrastructure layer") @PathVariable InfrastructureLayer layer
    ) {
        List<InfrastructureConfigResponse> configs = configService.listByLayer(layer);
        return ApiResponse.success(configs);
    }

    @Operation(
        summary = "Get configuration by ID",
        description = "Retrieve detailed information about a specific infrastructure configuration"
    )
    @GetMapping("/{id}")
    public ApiResponse<InfrastructureConfigResponse> getById(
        @Parameter(description = "Configuration ID") @PathVariable Long id
    ) {
        InfrastructureConfigResponse response = configService.getById(id);
        return ApiResponse.success(response);
    }

    @Operation(
        summary = "Update infrastructure configuration",
        description = "Update existing configuration. If provider type changes, license is re-validated. " +
            "Credentials are re-encrypted if changed."
    )
    @PutMapping("/{id}")
    public ApiResponse<InfrastructureConfigResponse> update(
        @Parameter(description = "Configuration ID") @PathVariable Long id,
        @Valid @RequestBody InfrastructureConfigRequest request
    ) {
        InfrastructureConfigResponse response = configService.update(id, request);
        return ApiResponse.success(response);
    }

    @Operation(
        summary = "Delete infrastructure configuration",
        description = "Soft delete a configuration. Cannot delete the last active configuration for a layer."
    )
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ApiResponse<Void> delete(
        @Parameter(description = "Configuration ID") @PathVariable Long id
    ) {
        configService.delete(id);
        return ApiResponse.success(null);
    }
}
