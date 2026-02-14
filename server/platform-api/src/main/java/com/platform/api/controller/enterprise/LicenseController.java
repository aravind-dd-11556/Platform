package com.platform.api.controller.enterprise;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.enterprise.*;
import com.platform.model.entity.enterprise.License;
import com.platform.model.entity.enterprise.LicenseFeatureFlag;
import com.platform.model.entity.enterprise.LicenseUsage;
import com.platform.service.enterprise.LicenseFeatureService;
import com.platform.service.enterprise.LicenseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/licenses")
@RequiredArgsConstructor
@Tag(name = "Licenses", description = "License management and feature control")
public class LicenseController {

    private final LicenseService licenseService;
    private final LicenseFeatureService featureService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create a new license")
    public ApiResponse<LicenseResponse> create(@RequestBody LicenseCreateRequest request) {
        License license = licenseService.createLicense(
                request.getOrganizationId(),
                request.getLicenseType(),
                request.getSubscriptionTier(),
                request.getStartDate(),
                request.getEndDate(),
                request.getMaxUsers(),
                request.getMaxStorageGb(),
                request.getMaxApiCallsPerMonth(),
                request.getFeatures(),
                request.getPricing()
        );
        return ApiResponse.success(toLicenseResponse(license));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "List all licenses for current tenant")
    public ApiResponse<List<LicenseResponse>> findAll() {
        return ApiResponse.success(licenseService.listAll().stream()
                .map(this::toLicenseResponse)
                .collect(Collectors.toList()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get license by ID")
    public ApiResponse<LicenseResponse> findById(@PathVariable Long id) {
        return ApiResponse.success(toLicenseResponse(licenseService.getById(id)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update license")
    public ApiResponse<LicenseResponse> update(@PathVariable Long id, @RequestBody LicenseUpdateRequest request) {
        License license = licenseService.updateLicense(
                id,
                request.getSubscriptionTier(),
                request.getEndDate(),
                request.getMaxUsers(),
                request.getMaxStorageGb(),
                request.getMaxApiCallsPerMonth(),
                request.getFeatures()
        );
        return ApiResponse.success(toLicenseResponse(license));
    }

    @PostMapping("/{id}/activate")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Activate a license")
    public ApiResponse<LicenseResponse> activate(@PathVariable Long id) {
        return ApiResponse.success(toLicenseResponse(licenseService.activateLicense(id)));
    }

    @PostMapping("/{id}/suspend")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Suspend a license")
    public ApiResponse<LicenseResponse> suspend(@PathVariable Long id, @RequestParam String reason) {
        return ApiResponse.success(toLicenseResponse(licenseService.suspendLicense(id, reason)));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Cancel a license")
    public ApiResponse<LicenseResponse> cancel(@PathVariable Long id) {
        return ApiResponse.success(toLicenseResponse(licenseService.cancelLicense(id)));
    }

    @GetMapping("/{id}/usage")
    @Operation(summary = "Get usage report for license")
    public ApiResponse<List<LicenseUsageResponse>> getUsage(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ApiResponse.success(licenseService.getUsageReport(startDate, endDate).stream()
                .map(this::toLicenseUsageResponse)
                .collect(Collectors.toList()));
    }

    @GetMapping("/current")
    @Operation(summary = "Get current tenant's license")
    public ApiResponse<LicenseResponse> getCurrent() {
        // This requires finding the active license for current tenant
        List<License> licenses = licenseService.listAll();
        License activeLicense = licenses.stream()
                .filter(l -> "ACTIVE".equals(l.getLicenseStatus().name()))
                .findFirst()
                .orElse(null);
        return ApiResponse.success(activeLicense != null ? toLicenseResponse(activeLicense) : null);
    }

    @GetMapping("/features")
    @Operation(summary = "List all available features for current license")
    public ApiResponse<List<String>> listFeatures() {
        // Return list of feature codes
        return ApiResponse.success(List.of(
                "CUSTOM_BRANDING", "ADVANCED_REPORTS", "GRAPHQL_API",
                "SANDBOX", "PORTALS", "UNLIMITED_RECORDS", "API_ACCESS"
        ));
    }

    @PostMapping("/features/{code}/check")
    @Operation(summary = "Check if a feature is enabled")
    public ApiResponse<FeatureCheckResponse> checkFeature(@PathVariable String code) {
        boolean isEnabled = licenseService.isFeatureEnabled(code);
        Long remaining = licenseService.getRemainingQuota(code);

        FeatureCheckResponse response = new FeatureCheckResponse();
        response.setFeatureCode(code);
        response.setIsEnabled(isEnabled);
        response.setQuota(null); // TODO: Get actual quota
        response.setUsed(0L); // TODO: Get actual usage
        response.setRemaining(remaining);

        return ApiResponse.success(response);
    }

    // Feature management endpoints
    @PostMapping("/{licenseId}/features")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Enable a feature for license")
    public ApiResponse<Void> enableFeature(
            @PathVariable Long licenseId,
            @RequestBody LicenseFeatureRequest request) {
        featureService.enableFeature(licenseId, request.getFeatureCode(), request.getQuota());
        return ApiResponse.success(null);
    }

    @DeleteMapping("/{licenseId}/features/{featureCode}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Disable a feature for license")
    public ApiResponse<Void> disableFeature(
            @PathVariable Long licenseId,
            @PathVariable String featureCode) {
        featureService.disableFeature(licenseId, featureCode);
        return ApiResponse.success(null);
    }

    // Helper methods
    private LicenseResponse toLicenseResponse(License license) {
        LicenseResponse response = new LicenseResponse();
        response.setId(license.getId());
        response.setLicenseKey(license.getLicenseKey());
        response.setLicenseType(license.getLicenseType().name());
        response.setSubscriptionTier(license.getSubscriptionTier() != null ? license.getSubscriptionTier().name() : null);
        response.setLicenseStatus(license.getLicenseStatus().name());
        response.setOrganizationId(license.getOrganizationId());
        response.setStartDate(license.getStartDate());
        response.setEndDate(license.getEndDate());
        response.setMaxUsers(license.getMaxUsers());
        response.setMaxStorageGb(license.getMaxStorageGb());
        response.setMaxApiCallsPerMonth(license.getMaxApiCallsPerMonth());
        response.setFeatures(license.getFeatures());
        response.setPricing(license.getPricing());
        response.setCreatedAt(license.getCreatedAt());
        response.setUpdatedAt(license.getUpdatedAt());
        return response;
    }

    private LicenseUsageResponse toLicenseUsageResponse(LicenseUsage usage) {
        LicenseUsageResponse response = new LicenseUsageResponse();
        response.setUsageDate(usage.getUsageDate());
        response.setActiveUsers(usage.getActiveUsers());
        response.setStorageUsedGb(usage.getStorageUsedGb());
        response.setApiCalls(usage.getApiCalls());
        response.setRecordsCreated(usage.getRecordsCreated());
        response.setRecordsUpdated(usage.getRecordsUpdated());
        return response;
    }
}
