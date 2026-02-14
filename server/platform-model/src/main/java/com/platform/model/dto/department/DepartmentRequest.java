package com.platform.model.dto.department;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class DepartmentRequest {
    @NotBlank
    private String name;
    private String description;
    private Long parentDepartmentId;
    private Long managerUserId;
    private String departmentCode;
}
