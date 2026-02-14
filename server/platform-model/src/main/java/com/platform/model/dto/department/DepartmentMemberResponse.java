package com.platform.model.dto.department;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class DepartmentMemberResponse {
    private Long id;
    private Long userId;
    private String username;
    private String email;
    private Long departmentId;
    private String departmentName;
    private String roleInDept;
    private Boolean isPrimary;
    private String assignedAt;
}
