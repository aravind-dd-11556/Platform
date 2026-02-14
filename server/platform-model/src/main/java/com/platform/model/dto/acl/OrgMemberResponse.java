package com.platform.model.dto.acl;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrgMemberResponse {

    private Long userId;
    private Long orgId;
    private Long siteId;
    private String roleInOrg;
    private String assignedAt;
}
