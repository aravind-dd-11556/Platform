package com.platform.api.controller.acl;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.acl.MfaEnableRequest;
import com.platform.model.dto.acl.MfaSetupResponse;
import com.platform.security.SecurityUtils;
import com.platform.service.acl.MfaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "MFA", description = "Multi-factor authentication setup and management")
@RestController
@RequestMapping("/api/v1/mfa")
@RequiredArgsConstructor
public class MfaController {

    private final MfaService mfaService;

    @PostMapping("/setup")
    public ApiResponse<MfaSetupResponse> setup() {
        Long userId = SecurityUtils.getCurrentUserId();
        Long tenantId = SecurityUtils.getCurrentTenantId();
        return ApiResponse.success(mfaService.setupMfa(userId, tenantId));
    }

    @PostMapping("/enable")
    public ApiResponse<Void> enable(@Valid @RequestBody MfaEnableRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        Long tenantId = SecurityUtils.getCurrentTenantId();
        mfaService.enableMfa(userId, tenantId, request.getCode());
        return ApiResponse.success(null);
    }

    @PostMapping("/disable")
    public ApiResponse<Void> disable(@Valid @RequestBody MfaEnableRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        Long tenantId = SecurityUtils.getCurrentTenantId();
        mfaService.disableMfa(userId, tenantId, request.getCode());
        return ApiResponse.success(null);
    }

    @PostMapping("/backup-codes/regenerate")
    public ApiResponse<List<String>> regenerateBackupCodes(@Valid @RequestBody MfaEnableRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        Long tenantId = SecurityUtils.getCurrentTenantId();
        return ApiResponse.success(mfaService.regenerateBackupCodes(userId, tenantId, request.getCode()));
    }
}
