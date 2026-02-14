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
public class AuditLogResponse {
    private Long id;
    private Long tenantId;
    private Long userId;
    private String username;
    private String action;
    private String category;
    private String resourceType;
    private String resourceId;
    private String description;
    private Map<String, Object> details;
    private String ipAddress;
    private String correlationId;
    private String status;
    private String createdAt;
}
