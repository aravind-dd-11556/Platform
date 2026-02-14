package com.platform.model.dto.enterprise;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SandboxUpdateRequest {
    private String sandboxName;
    private Boolean autoResetEnabled;
    private Integer resetIntervalDays;
    private Instant expiresAt;
}
