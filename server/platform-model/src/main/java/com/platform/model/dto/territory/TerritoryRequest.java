package com.platform.model.dto.territory;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class TerritoryRequest {
    @NotBlank
    private String name;
    private String description;
    private Long parentTerritoryId;
    private String territoryType = "REGION";
    private String territoryCode;
}
