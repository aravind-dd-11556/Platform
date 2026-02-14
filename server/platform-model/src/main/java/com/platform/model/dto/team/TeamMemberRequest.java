package com.platform.model.dto.team;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class TeamMemberRequest {
    @NotNull
    private Long userId;
    private String roleInTeam = "MEMBER";  // MEMBER, LEAD, MANAGER
}
