package com.platform.model.dto.team;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class TeamResponse {
    private Long id;
    private Long tenantId;
    private String name;
    private String description;
    private String teamType;
    private Long ownerUserId;
    private String ownerUsername;
    private String status;
    private Integer memberCount;
    private String createdAt;
    private String updatedAt;
}
