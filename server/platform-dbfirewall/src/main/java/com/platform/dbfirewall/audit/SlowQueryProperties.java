package com.platform.dbfirewall.audit;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "platform.dbfirewall.slow-query")
public class SlowQueryProperties {
    private boolean enabled = true;
    private long thresholdMs = 500;
}
