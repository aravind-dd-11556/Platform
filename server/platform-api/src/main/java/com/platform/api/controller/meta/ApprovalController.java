package com.platform.api.controller.meta;

import com.platform.common.context.TenantContext;
import com.platform.common.response.ApiResponse;
import com.platform.model.dto.workflow.ApprovalActionRequest;
import com.platform.model.dto.workflow.ApprovalChainRequest;
import com.platform.model.dto.workflow.ApprovalChainResponse;
import com.platform.model.dto.workflow.ApprovalResponse;
import com.platform.service.workflow.ApprovalChainService;
import com.platform.service.workflow.ApprovalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/approvals")
@RequiredArgsConstructor
@Tag(name = "Approvals", description = "Approval workflow management")
public class ApprovalController {

    private final ApprovalService service;
    private final ApprovalChainService approvalChainService;

    @GetMapping("/pending")
    @Operation(summary = "Get pending approvals for the current user")
    public ApiResponse<List<ApprovalResponse>> getPendingApprovals() {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long userId = TenantContext.getUserId();
        return ApiResponse.success(service.getPendingApprovals(tenantId, userId));
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Approve a pending approval request")
    public ApiResponse<ApprovalResponse> approve(@PathVariable Long id,
                                                 @RequestBody(required = false) ApprovalActionRequest request) {
        String comments = request != null ? request.getComments() : null;
        return ApiResponse.success(service.approve(id, comments));
    }

    @PostMapping("/{id}/reject")
    @Operation(summary = "Reject a pending approval request")
    public ApiResponse<ApprovalResponse> reject(@PathVariable Long id,
                                                @RequestBody(required = false) ApprovalActionRequest request) {
        String comments = request != null ? request.getComments() : null;
        return ApiResponse.success(service.reject(id, comments));
    }

    // --- Multi-level approval chain endpoints ---

    @PostMapping("/chains")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a multi-step approval chain")
    public ApiResponse<ApprovalChainResponse> createChain(@Valid @RequestBody ApprovalChainRequest request) {
        return ApiResponse.success(approvalChainService.createChain(request));
    }

    @GetMapping("/chains/pending")
    @Operation(summary = "Get approval chains pending my action")
    public ApiResponse<List<ApprovalChainResponse>> getChainPending() {
        return ApiResponse.success(approvalChainService.getPendingApprovals());
    }

    @GetMapping("/chains/my-requests")
    @Operation(summary = "Get approval chains I requested")
    public ApiResponse<List<ApprovalChainResponse>> getMyChainRequests() {
        return ApiResponse.success(approvalChainService.getMyRequests());
    }

    @GetMapping("/chains/{id}")
    @Operation(summary = "Get approval chain detail")
    public ApiResponse<ApprovalChainResponse> getChain(@PathVariable Long id) {
        return ApiResponse.success(approvalChainService.getChain(id));
    }

    @PostMapping("/chains/{id}/approve")
    @Operation(summary = "Approve the current step in a chain")
    public ApiResponse<ApprovalChainResponse> approveChainStep(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, String> body) {
        String comments = body != null ? body.get("comments") : null;
        return ApiResponse.success(approvalChainService.approve(id, comments));
    }

    @PostMapping("/chains/{id}/reject")
    @Operation(summary = "Reject the current step in a chain")
    public ApiResponse<ApprovalChainResponse> rejectChainStep(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, String> body) {
        String comments = body != null ? body.get("comments") : null;
        return ApiResponse.success(approvalChainService.reject(id, comments));
    }
}
