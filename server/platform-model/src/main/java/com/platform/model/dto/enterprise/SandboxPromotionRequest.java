package com.platform.model.dto.enterprise;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SandboxPromotionRequest {
    private Long targetTenantId;
    private String promotionType; // FULL, PARTIAL, SCHEMA_ONLY, DATA_ONLY
    private List<Long> entitiesPromoted; // Entity IDs
    private List<String> entityNames; // Entity names
}
