package com.platform.api.controller.admin;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.audit.RetentionPolicyResponse;
import com.platform.model.dto.audit.RetentionPolicyUpdateRequest;
import com.platform.security.SecurityUtils;
import com.platform.service.compliance.ComplianceReportService;
import com.platform.service.compliance.GdprService;
import com.platform.service.compliance.RetentionPolicyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;

@Tag(name = "Compliance", description = "GDPR, compliance reports, and retention policies")
@RestController
@RequestMapping("/api/v1/admin/compliance")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class ComplianceController {

    private final GdprService gdprService;
    private final ComplianceReportService reportService;
    private final RetentionPolicyService retentionPolicyService;

    // --- GDPR ---

    @PostMapping("/gdpr/export/{userId}")
    @Operation(summary = "Export all data for a user (GDPR right of access)")
    public ApiResponse<Map<String, Object>> exportUserData(@PathVariable Long userId) {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        return ApiResponse.success(gdprService.exportUserData(userId, tenantId));
    }

    @PostMapping("/gdpr/erase/{userId}")
    @Operation(summary = "Anonymize/erase user data (GDPR right to erasure)")
    public ApiResponse<Map<String, Object>> eraseUserData(@PathVariable Long userId) {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        return ApiResponse.success(gdprService.eraseUserData(userId, tenantId));
    }

    // --- Retention Policies ---

    @GetMapping("/retention")
    @Operation(summary = "Get data retention policy for current tenant")
    public ApiResponse<RetentionPolicyResponse> getRetentionPolicy() {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        return ApiResponse.success(retentionPolicyService.getPolicy(tenantId));
    }

    @PutMapping("/retention")
    @Operation(summary = "Update data retention policy")
    public ApiResponse<RetentionPolicyResponse> updateRetentionPolicy(
            @Valid @RequestBody RetentionPolicyUpdateRequest request) {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        return ApiResponse.success(retentionPolicyService.updatePolicy(tenantId, request));
    }

    // --- Compliance Reports ---

    @GetMapping("/reports/audit-summary")
    @Operation(summary = "Generate audit summary report")
    public ApiResponse<Map<String, Object>> auditSummaryReport(
            @RequestParam String startDate, @RequestParam String endDate) {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        return ApiResponse.success(reportService.generateAuditSummaryReport(
                tenantId, Instant.parse(startDate), Instant.parse(endDate)));
    }

    @GetMapping("/reports/access")
    @Operation(summary = "Generate access control report")
    public ApiResponse<Map<String, Object>> accessReport(
            @RequestParam String startDate, @RequestParam String endDate) {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        return ApiResponse.success(reportService.generateAccessReport(
                tenantId, Instant.parse(startDate), Instant.parse(endDate)));
    }

    @GetMapping("/reports/security")
    @Operation(summary = "Generate security report")
    public ApiResponse<Map<String, Object>> securityReport(
            @RequestParam String startDate, @RequestParam String endDate) {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        return ApiResponse.success(reportService.generateSecurityReport(
                tenantId, Instant.parse(startDate), Instant.parse(endDate)));
    }

    @GetMapping("/reports/data-inventory")
    @Operation(summary = "Generate data inventory report")
    public ApiResponse<Map<String, Object>> dataInventoryReport() {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        return ApiResponse.success(reportService.generateDataInventoryReport(tenantId));
    }
}
