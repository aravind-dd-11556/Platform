package com.platform.model.dto.acl;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecordShareResponse {
    private Long id;
    private Long entityId;
    private Long recordId;
    private Long userId;
    private String username;
    private Long roleId;
    private String roleName;
    private Long teamId;
    private String teamName;
    private Long departmentId;
    private String departmentName;
    private String accessType;
    private String createdAt;
}
