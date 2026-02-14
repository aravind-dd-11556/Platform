package com.platform.model.dto.enterprise;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PortalUserResponse {
    private Long id;
    private Long portalId;
    private Long userId;
    private String username;
    private String accessLevel;
    private Instant grantedAt;
    private Instant lastAccessedAt;
}
