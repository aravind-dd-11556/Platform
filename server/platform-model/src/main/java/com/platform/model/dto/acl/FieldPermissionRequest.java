package com.platform.model.dto.acl;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FieldPermissionRequest {

    @NotNull(message = "fieldId is required")
    private Long fieldId;

    @NotNull(message = "roleId is required")
    private Long roleId;

    @Builder.Default
    private Boolean canRead = true;

    @Builder.Default
    private Boolean canEdit = true;
}
