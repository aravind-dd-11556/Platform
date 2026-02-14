package com.platform.model.dto.audit;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RetentionPolicyResponse {
    private Long id;
    private Long tenantId;
    private Integer auditLogDays;
    private Integer eventLogDays;
    private Integer loginLogDays;
    private Integer docLogDays;
    private String updatedAt;
}
