package com.platform.model.dto.acl;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FieldPermissionResponse {
    private Long id;
    private Long entityId;
    private Long fieldId;
    private String fieldName;
    private Long roleId;
    private String roleName;
    private Boolean canRead;
    private Boolean canEdit;
}
