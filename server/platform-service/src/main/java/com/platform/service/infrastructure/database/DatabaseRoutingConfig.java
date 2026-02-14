package com.platform.service.infrastructure.database;

import com.zaxxer.hikari.HikariDataSource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import javax.sql.DataSource;

/**
 * Configures multi-tenant database routing.
 *
 * When enabled (platform.database.routing.enabled=true), replaces the
 * default single DataSource with a TenantRoutingDataSource that
 * dynamically routes connections to the correct PostgreSQL instance
 * per tenant.
 *
 * When disabled (default), the standard application.yml DataSource is used
 * for all tenants — zero impact on existing behavior.
 */
@Configuration
@ConditionalOnProperty(name = "platform.database.routing.enabled", havingValue = "true")
@Slf4j
public class DatabaseRoutingConfig {

    @Value("${spring.datasource.url}")
    private String defaultUrl;

    @Value("${spring.datasource.username}")
    private String defaultUsername;

    @Value("${spring.datasource.password}")
    private String defaultPassword;

    @Value("${spring.datasource.hikari.maximum-pool-size:20}")
    private int maxPoolSize;

    @Value("${spring.datasource.hikari.minimum-idle:5}")
    private int minIdle;

    /**
     * Primary DataSource bean — the TenantRoutingDataSource.
     * This replaces Spring Boot's auto-configured DataSource.
     * JPA, Flyway, and all repositories use this transparently.
     */
    @Bean
    @Primary
    public DataSource dataSource(DatabaseConnectionFactory connectionFactory) {
        log.info("Enabling multi-tenant database routing");

        // Create the default HikariDataSource (same as application.yml config)
        HikariDataSource defaultDs = new HikariDataSource();
        defaultDs.setPoolName("default-primary");
        defaultDs.setJdbcUrl(defaultUrl);
        defaultDs.setUsername(defaultUsername);
        defaultDs.setPassword(defaultPassword);
        defaultDs.setMaximumPoolSize(maxPoolSize);
        defaultDs.setMinimumIdle(minIdle);
        defaultDs.setIdleTimeout(300_000);
        defaultDs.setConnectionTimeout(30_000);

        TenantRoutingDataSource routingDs = new TenantRoutingDataSource(defaultDs, connectionFactory);

        log.info("Multi-tenant database routing active: default={}, maxPool={}", defaultUrl, maxPoolSize);
        return routingDs;
    }
}
