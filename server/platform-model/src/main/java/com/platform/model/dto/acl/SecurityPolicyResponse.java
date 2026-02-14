package com.platform.model.dto.acl;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SecurityPolicyResponse {
    private Long id;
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
    private List<String> ipWhitelist;
    private List<String> ipBlacklist;
}
