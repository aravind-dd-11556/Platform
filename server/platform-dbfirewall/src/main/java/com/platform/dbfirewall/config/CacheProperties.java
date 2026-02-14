package com.platform.dbfirewall.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "platform.cache")
public class CacheProperties {
    private boolean enabled = true;
    private long defaultTtlMinutes = 30;
    private long entitiesTtlMinutes = 60;
    private long fieldsTtlMinutes = 60;
    private long validationRulesTtlMinutes = 60;
    private long searchResultsTtlMinutes = 3;
    private long entityAccessTtlMinutes = 10;
    private long fieldPermissionsTtlMinutes = 10;
}
