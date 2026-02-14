package com.platform.model.dto.enterprise;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PortalUserRequest {
    private Long userId;
    private String accessLevel; // VIEWER, CONTRIBUTOR, ADMIN
}
