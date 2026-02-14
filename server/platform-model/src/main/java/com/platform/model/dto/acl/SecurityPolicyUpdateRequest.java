package com.platform.model.dto.acl;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SecurityPolicyUpdateRequest {
    private Integer minPasswordLength;
    private Boolean requireUppercase;
    private Boolean requireLowercase;
    private Boolean requireDigit;
    private Boolean requireSpecialChar;
    private Integer passwordExpiryDays;
    private Integer passwordHistoryCount;
    private Integer maxLoginAttempts;
    private Integer lockoutDurationMins;
    private Integer sessionTimeoutMins;
}
