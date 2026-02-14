package com.platform.model.dto.territory;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class TerritoryUserResponse {
    private Long id;
    private Long userId;
    private String username;
    private String email;
    private Long territoryId;
    private String territoryName;
    private String roleInTerritory;
    private String assignedAt;
}
