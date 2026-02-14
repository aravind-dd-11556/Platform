package com.platform.model.dto.acl;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApiKeyCreateRequest {

    @NotBlank(message = "API key name is required")
    private String name;

    private String scopes;
    private String ipWhitelist;
    private String expiresAt;
}
