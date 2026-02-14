package com.platform.model.dto.audit;

import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RetentionPolicyUpdateRequest {
    @Min(1)
    private Integer auditLogDays;
    @Min(1)
    private Integer eventLogDays;
    @Min(1)
    private Integer loginLogDays;
    @Min(1)
    private Integer docLogDays;
}
