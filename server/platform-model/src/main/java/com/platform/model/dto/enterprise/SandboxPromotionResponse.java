package com.platform.model.dto.enterprise;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SandboxPromotionResponse {
    private Long id;
    private Long sandboxId;
    private Long targetTenantId;
    private String promotionType;
    private String[] entitiesPromoted;
    private Integer recordsPromoted;
    private String promotionStatus;
    private String errorMessage;
    private Instant startedAt;
    private Instant completedAt;
}
