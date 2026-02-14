package com.platform.model.dto.team;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class TeamMemberResponse {
    private Long id;
    private Long userId;
    private String username;
    private String email;
    private Long teamId;
    private String teamName;
    private String roleInTeam;
    private String joinedAt;
}
