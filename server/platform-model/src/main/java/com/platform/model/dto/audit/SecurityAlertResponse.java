package com.platform.model.dto.audit;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SecurityAlertResponse {
    private Long id;
    private Long tenantId;
    private String alertType;
    private String severity;
    private String description;
    private Map<String, Object> details;
    private String sourceIp;
    private Long userId;
    private String status;
    private Long resolvedBy;
    private String resolvedAt;
    private String resolutionNote;
    private String createdAt;
}
