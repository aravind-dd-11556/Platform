package com.platform.model.dto.acl;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CrossOrgAccessRequest {

    @NotNull(message = "Source organization ID is required")
    private Long sourceOrgId;

    @NotNull(message = "Target organization ID is required")
    private Long targetOrgId;

    private String accessLevel;
    private Instant expiresAt;
}
