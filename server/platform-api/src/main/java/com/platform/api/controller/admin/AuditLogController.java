package com.platform.api.controller.admin;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.audit.AuditLogResponse;
import com.platform.service.audit.AuditLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@Tag(name = "Audit Log", description = "Immutable audit trail (admin only)")
@RestController
@RequestMapping("/api/v1/admin/audit-logs")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AuditLogController {

    private final AuditLogService auditLogService;

    @GetMapping
    @Operation(summary = "List audit logs with filtering")
    public ApiResponse<List<AuditLogResponse>> listAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String resourceType,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {

        Sort sort = sortDir.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();
        PageRequest pageable = PageRequest.of(page, size, sort);

        Instant start = startDate != null ? Instant.parse(startDate) : null;
        Instant end = endDate != null ? Instant.parse(endDate) : null;

        Page<AuditLogResponse> result = auditLogService.findAuditLogs(
                action, category, userId, resourceType, start, end, pageable);
        return ApiResponse.success(result.getContent());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get audit log entry by ID")
    public ApiResponse<AuditLogResponse> getAuditLog(@PathVariable Long id) {
        return auditLogService.findById(id)
                .map(ApiResponse::success)
                .orElseGet(() -> ApiResponse.success(null));
    }

    @GetMapping("/summary")
    @Operation(summary = "Get audit summary (action/category counts)")
    public ApiResponse<Map<String, Object>> getAuditSummary(
            @RequestParam(defaultValue = "30") int days) {
        return ApiResponse.success(auditLogService.getSummary(days));
    }

    @GetMapping("/export")
    @Operation(summary = "Export audit logs as CSV")
    public void exportAuditLogs(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            HttpServletResponse response) throws IOException {
        Instant start = startDate != null ? Instant.parse(startDate) : null;
        Instant end = endDate != null ? Instant.parse(endDate) : null;
        auditLogService.exportCsv(start, end, response);
    }
}
