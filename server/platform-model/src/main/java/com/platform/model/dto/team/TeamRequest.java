package com.platform.model.dto.team;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class TeamRequest {
    @NotBlank
    private String name;
    private String description;
    private String teamType = "STANDARD";  // STANDARD, PROJECT, SUPPORT, SALES
    private Long ownerUserId;
}
