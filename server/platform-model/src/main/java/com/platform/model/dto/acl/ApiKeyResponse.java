package com.platform.model.dto.acl;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiKeyResponse {
    private Long id;
    private String name;
    private String keyPrefix;
    private String scopes;
    private String ipWhitelist;
    private String expiresAt;
    private String lastUsedAt;
    private Long usageCount;
    private String status;
    private String createdAt;
    // Only populated on creation
    private String plainTextKey;
}
