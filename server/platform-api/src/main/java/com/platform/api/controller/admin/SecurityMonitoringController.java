package com.platform.api.controller.admin;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.audit.SecurityAlertResponse;
import com.platform.model.dto.audit.SecurityAlertUpdateRequest;
import com.platform.security.SecurityUtils;
import com.platform.service.monitoring.SecurityAlertService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Tag(name = "Security Monitoring", description = "Security alerts and anomaly detection")
@RestController
@RequestMapping("/api/v1/admin/security/alerts")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class SecurityMonitoringController {

    private final SecurityAlertService alertService;

    @GetMapping
    @Operation(summary = "List security alerts with filtering")
    public ApiResponse<List<SecurityAlertResponse>> listAlerts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String alertType,
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        PageRequest pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Instant start = startDate != null ? Instant.parse(startDate) : null;
        Instant end = endDate != null ? Instant.parse(endDate) : null;

        Page<SecurityAlertResponse> result = alertService.findAlerts(
                tenantId, alertType, severity, status, start, end, pageable);
        return ApiResponse.success(result.getContent());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get security alert details")
    public ApiResponse<SecurityAlertResponse> getAlert(@PathVariable Long id) {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        return alertService.findById(id, tenantId)
                .map(ApiResponse::success)
                .orElseGet(() -> ApiResponse.success(null));
    }

    @GetMapping("/summary")
    @Operation(summary = "Get alert count summary by status")
    public ApiResponse<Map<String, Object>> getAlertSummary() {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        return ApiResponse.success(alertService.getAlertSummary(tenantId));
    }

    @PostMapping("/{id}/acknowledge")
    @Operation(summary = "Acknowledge a security alert")
    public ApiResponse<SecurityAlertResponse> acknowledgeAlert(@PathVariable Long id) {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        return ApiResponse.success(alertService.acknowledgeAlert(id, tenantId));
    }

    @PostMapping("/{id}/resolve")
    @Operation(summary = "Resolve a security alert")
    public ApiResponse<SecurityAlertResponse> resolveAlert(
            @PathVariable Long id, @RequestBody SecurityAlertUpdateRequest request) {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        Long userId = SecurityUtils.getCurrentUserId();
        return ApiResponse.success(alertService.resolveAlert(id, tenantId, userId, request.getResolutionNote()));
    }

    @PostMapping("/{id}/dismiss")
    @Operation(summary = "Dismiss a security alert")
    public ApiResponse<SecurityAlertResponse> dismissAlert(@PathVariable Long id) {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        return ApiResponse.success(alertService.dismissAlert(id, tenantId));
    }
}
