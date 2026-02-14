package com.platform.security.ratelimit;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "platform.security.rate-limit")
public class RateLimitProperties {
    private boolean enabled = true;
    private int requestsPerMinutePerUser = 120;
    private int requestsPerMinutePerTenant = 600;
    private int burstCapacity = 30;
    private int retryAfterSeconds = 60;
    private String[] excludedPaths = {"/api/v1/health", "/api/v1/auth/**", "/actuator/**", "/api-docs/**", "/swagger-ui/**"};
}
