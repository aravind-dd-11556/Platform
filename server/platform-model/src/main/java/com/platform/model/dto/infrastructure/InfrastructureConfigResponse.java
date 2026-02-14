package com.platform.model.dto.infrastructure;

import com.platform.model.entity.infrastructure.InfrastructureLayer;
import com.platform.model.entity.infrastructure.ProviderType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;

/**
 * Response DTO for infrastructure configuration
 * Masks sensitive credential fields for security
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InfrastructureConfigResponse {

    private Long id;
    private Long tenantId;
    private InfrastructureLayer infrastructureLayer;
    private ProviderType providerType;

    /**
     * Provider configuration with sensitive fields masked
     * Credential fields (accessKeyId, secretAccessKey, serviceAccountJson, accessKey)
     * are replaced with "***MASKED***"
     */
    private Map<String, Object> providerConfig;

    private Boolean isActive;
    private Boolean isDefault;
    private String status;

    // Audit fields
    private Instant createdAt;
    private Instant updatedAt;
    private Long createdBy;
    private Long updatedBy;
}
