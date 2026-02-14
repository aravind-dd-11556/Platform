package com.platform.model.dto.acl;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginAttemptResponse {
    private Long id;
    private String username;
    private String ipAddress;
    private Boolean success;
    private String failureReason;
    private String attemptedAt;
}
