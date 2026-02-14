package com.platform.model.dto.acl;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MfaEnableRequest {

    @NotBlank(message = "TOTP code is required to enable MFA")
    private String code;
}
