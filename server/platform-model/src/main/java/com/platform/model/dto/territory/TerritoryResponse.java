package com.platform.model.dto.territory;

import lombok.Builder;
import lombok.Data;
import java.util.List;

@Data
@Builder
public class TerritoryResponse {
    private Long id;
    private Long tenantId;
    private String name;
    private String description;
    private Long parentTerritoryId;
    private String parentTerritoryName;
    private String territoryType;
    private String territoryCode;
    private String status;
    private Integer assignedUserCount;
    private List<TerritoryResponse> children;
    private String createdAt;
    private String updatedAt;
}
