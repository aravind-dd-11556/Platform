package com.platform.model.dto.department;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class DepartmentMemberRequest {
    @NotNull
    private Long userId;
    private String roleInDept = "MEMBER";   // MEMBER, MANAGER, HEAD
    private Boolean isPrimary = false;
}
