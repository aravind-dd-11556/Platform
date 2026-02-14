package com.platform.model.dto.department;

import lombok.Builder;
import lombok.Data;
import java.util.List;

@Data
@Builder
public class DepartmentResponse {
    private Long id;
    private Long tenantId;
    private String name;
    private String description;
    private Long parentDepartmentId;
    private String parentDepartmentName;
    private Long managerUserId;
    private String managerUsername;
    private String departmentCode;
    private String status;
    private Integer memberCount;
    private List<DepartmentResponse> children;
    private String createdAt;
    private String updatedAt;
}
