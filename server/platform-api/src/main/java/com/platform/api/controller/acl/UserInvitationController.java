package com.platform.api.controller.acl;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.acl.*;
import com.platform.security.SecurityUtils;
import com.platform.service.acl.UserInvitationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "User Invitations", description = "Invite users to the platform")
@RestController
@RequiredArgsConstructor
public class UserInvitationController {

    private final UserInvitationService invitationService;

    // --- Admin endpoints ---

    @PostMapping("/api/v1/invitations")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<InvitationResponse> invite(@Valid @RequestBody InviteRequest request) {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        Long userId = SecurityUtils.getCurrentUserId();
        return ApiResponse.success(invitationService.invite(tenantId, userId, request));
    }

    @PostMapping("/api/v1/invitations/bulk")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<List<InvitationResponse>> bulkInvite(@Valid @RequestBody BulkInviteRequest request) {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        Long userId = SecurityUtils.getCurrentUserId();
        return ApiResponse.success(invitationService.bulkInvite(tenantId, userId, request));
    }

    @GetMapping("/api/v1/invitations")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<InvitationResponse>> list() {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        return ApiResponse.success(invitationService.list(tenantId));
    }

    @DeleteMapping("/api/v1/invitations/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> cancel(@PathVariable Long id) {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        invitationService.cancel(id, tenantId);
        return ApiResponse.success(null);
    }

    // --- Public endpoints ---

    @GetMapping("/api/v1/auth/invitations/{token}")
    public ApiResponse<InvitationResponse> getByToken(@PathVariable String token) {
        return ApiResponse.success(invitationService.getByToken(token));
    }

    @PostMapping("/api/v1/auth/invitations/{token}/accept")
    public ApiResponse<AuthResponse> accept(@PathVariable String token,
                                             @Valid @RequestBody AcceptInvitationRequest request) {
        return ApiResponse.success(invitationService.acceptInvitation(token, request));
    }
}
