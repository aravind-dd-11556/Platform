package com.platform.api.controller.acl;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.acl.LoginAttemptResponse;
import com.platform.model.dto.acl.SecurityPolicyResponse;
import com.platform.model.dto.acl.SecurityPolicyUpdateRequest;
import com.platform.model.entity.SecurityPolicy;
import com.platform.repository.acl.LoginAttemptRepository;
import com.platform.security.SecurityUtils;
import com.platform.service.acl.SecurityPolicyService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Security Policies", description = "Password policies and login attempt tracking")
@RestController
@RequestMapping("/api/v1/security-policy")
@RequiredArgsConstructor
public class SecurityPolicyController {

    private final SecurityPolicyService securityPolicyService;
    private final LoginAttemptRepository loginAttemptRepository;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<SecurityPolicyResponse> getPolicy() {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        SecurityPolicy policy = securityPolicyService.getPolicy(tenantId);
        return ApiResponse.success(securityPolicyService.toResponse(policy));
    }

    @PutMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<SecurityPolicyResponse> updatePolicy(@RequestBody SecurityPolicyUpdateRequest request) {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        SecurityPolicy policy = securityPolicyService.updatePolicy(tenantId, request);
        return ApiResponse.success(securityPolicyService.toResponse(policy));
    }

    @GetMapping("/login-attempts")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<LoginAttemptResponse>> getLoginAttempts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        Long tenantId = SecurityUtils.getCurrentTenantId();
        var attempts = loginAttemptRepository
                .findByTenantIdOrderByAttemptedAtDesc(tenantId, PageRequest.of(page, size));
        List<LoginAttemptResponse> responses = attempts.getContent().stream()
                .map(a -> LoginAttemptResponse.builder()
                        .id(a.getId())
                        .username(a.getUsername())
                        .ipAddress(a.getIpAddress())
                        .success(a.getSuccess())
                        .failureReason(a.getFailureReason())
                        .attemptedAt(a.getAttemptedAt() != null ? a.getAttemptedAt().toString() : null)
                        .build())
                .toList();
        return ApiResponse.success(responses);
    }
}
