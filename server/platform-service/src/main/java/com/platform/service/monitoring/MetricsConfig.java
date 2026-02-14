package com.platform.service.monitoring;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.config.MeterFilter;
import org.springframework.boot.actuate.autoconfigure.metrics.MeterRegistryCustomizer;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MetricsConfig {

    @Bean
    MeterRegistryCustomizer<MeterRegistry> commonTags() {
        return registry -> registry.config()
                .commonTags("application", "universal-saas-platform")
                .meterFilter(MeterFilter.maximumAllowableTags("platform.api.duration", "path", 100,
                        MeterFilter.deny()));
    }

    @Bean
    FilterRegistrationBean<MetricsFilter> metricsFilterRegistration(PlatformMetricsService metricsService) {
        FilterRegistrationBean<MetricsFilter> reg = new FilterRegistrationBean<>();
        reg.setFilter(new MetricsFilter(metricsService));
        reg.addUrlPatterns("/api/*");
        reg.setOrder(1);
        return reg;
    }
}
