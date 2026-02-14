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
public class RecordShareRequest {

    private Long userId;
    private Long roleId;
    private Long teamId;
    private Long departmentId;

    @NotNull(message = "accessType is required (ALLOW or DENY)")
    private String accessType;
}
