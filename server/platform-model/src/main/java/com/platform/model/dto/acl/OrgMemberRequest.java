package com.platform.model.dto.acl;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrgMemberRequest {

    @NotNull(message = "User ID is required")
    private Long userId;

    private Long siteId;
    private String roleInOrg;
}
