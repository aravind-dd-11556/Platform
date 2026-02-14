package com.platform.model.dto.webhook;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * Request DTO for creating/updating webhook endpoints
 */
@Data
public class WebhookEndpointRequest {

    @NotBlank(message = "Webhook name is required")
    @Size(max = 255, message = "Name must not exceed 255 characters")
    private String name;

    @NotBlank(message = "Webhook URL is required")
    @Pattern(regexp = "^https?://.*", message = "URL must start with http:// or https://")
    private String url;

    /**
     * Optional custom HMAC secret
     * If not provided, a random secret will be generated
     */
    private String secret;

    @NotEmpty(message = "At least one event must be specified")
    private List<String> events;

    /**
     * Optional: filter to specific entity ID
     * If null, webhook receives events for all entities
     */
    private Long entityId;

    private Boolean isActive;

    /**
     * Optional custom HTTP headers
     * Example: {"Authorization": "Bearer token"}
     */
    private Map<String, String> headers;

    private Map<String, Object> metadata;
}
