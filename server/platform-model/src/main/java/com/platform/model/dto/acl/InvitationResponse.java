package com.platform.model.dto.acl;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InvitationResponse {

    private Long id;
    private String email;
    private Long roleId;
    private String status;
    private String expiresAt;
    private String acceptedAt;
    private String createdAt;
    private Long invitedBy;
}
