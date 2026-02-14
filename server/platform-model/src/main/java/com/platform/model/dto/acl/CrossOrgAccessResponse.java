package com.platform.model.dto.acl;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrossOrgAccessResponse {

    private Long id;
    private Long sourceOrgId;
    private Long targetOrgId;
    private String accessLevel;
    private Long grantedBy;
    private String expiresAt;
    private String status;
    private String createdAt;
}
