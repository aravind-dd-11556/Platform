package com.platform.model.dto.territory;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class TerritoryUserRequest {
    @NotNull
    private Long userId;
    private String roleInTerritory = "ASSIGNED";  // OWNER, ASSIGNED, BACKUP
}
