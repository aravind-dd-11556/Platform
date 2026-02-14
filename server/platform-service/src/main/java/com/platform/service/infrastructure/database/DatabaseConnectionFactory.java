package com.platform.service.infrastructure.database;

import com.platform.model.entity.infrastructure.InfrastructureLayer;
import com.platform.model.entity.infrastructure.TenantInfrastructureConfig;
import com.platform.service.infrastructure.InfrastructureConfigService;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Factory for creating and caching per-tenant DataSource instances
 * based on tenant_infrastructure_config DATABASE layer configuration.
 *
 * All providers use PostgreSQL — only the connection endpoint differs:
 * - AWS:        RDS PostgreSQL
 * - GCP:        Cloud SQL PostgreSQL
 * - Azure:      Azure Database for PostgreSQL
 * - ON_PREMISE: Self-hosted PostgreSQL (default from application.yml)
 *
 * Configuration keys (in providerConfig JSON):
 * - host: PostgreSQL host [required for cloud]
 * - port: PostgreSQL port (default: 5432)
 * - database: Database name (default: platform_db)
 * - username: Database username [required for cloud]
 * - password: Database password [required for cloud]
 * - maxPoolSize: HikariCP max pool size (default: 15)
 * - minIdle: HikariCP min idle connections (default: 3)
 * - sslMode: SSL mode (default: "require" for cloud, "disable" for on-premise)
 */
@Component
@Slf4j
public class DatabaseConnectionFactory {

    private final InfrastructureConfigService configService;
    private final DataSource defaultDataSource;

    // Cache of DataSource instances per tenant
    private final Map<Long, CachedDataSource> cache = new ConcurrentHashMap<>();

    // Cache TTL (60 minutes)
    private static final long CACHE_TTL_MS = 60 * 60 * 1000;

    public DatabaseConnectionFactory(InfrastructureConfigService configService,
                                      DataSource defaultDataSource) {
        this.configService = configService;
        this.defaultDataSource = defaultDataSource;
    }

    /**
     * Get DataSource for the given tenant.
     * Returns the default DataSource if no DATABASE config exists for the tenant.
     */
    public DataSource getDataSource(Long tenantId) {
        if (tenantId == null) {
            return defaultDataSource;
        }

        // Check cache first
        CachedDataSource cached = cache.get(tenantId);
        if (cached != null && !cached.isExpired()) {
            return cached.getDataSource();
        }

        // Cache miss or expired — resolve from config
        DataSource ds = resolveDataSource(tenantId);
        cache.put(tenantId, new CachedDataSource(ds, System.currentTimeMillis() + CACHE_TTL_MS));
        return ds;
    }

    /**
     * Invalidate cached DataSource for a tenant (called when DATABASE config changes)
     */
    public void invalidateCache(Long tenantId) {
        CachedDataSource removed = cache.remove(tenantId);
        if (removed != null && removed.getDataSource() instanceof HikariDataSource hds) {
            log.info("Closing HikariDataSource for tenant {} (pool: {})", tenantId, hds.getPoolName());
            hds.close();
        }
    }

    /**
     * Invalidate all cached DataSources
     */
    public void invalidateAll() {
        cache.forEach((tenantId, cached) -> {
            if (cached.getDataSource() instanceof HikariDataSource hds) {
                hds.close();
            }
        });
        cache.clear();
        log.info("Closed and cleared all cached tenant DataSources");
    }

    /**
     * Resolve DataSource from tenant infrastructure configuration.
     * Falls back to default DataSource if no DATABASE config found.
     */
    private DataSource resolveDataSource(Long tenantId) {
        try {
            TenantInfrastructureConfig config = configService.getDefaultConfig(
                    tenantId, InfrastructureLayer.DATABASE);

            Map<String, Object> providerConfig = config.getProviderConfig();
            if (providerConfig == null || providerConfig.isEmpty()) {
                log.debug("Empty DATABASE config for tenant {}, using default DataSource", tenantId);
                return defaultDataSource;
            }

            // Check if this is ON_PREMISE with no custom host → use default
            String host = (String) providerConfig.get("host");
            if (host == null || host.isEmpty()) {
                log.debug("No host in DATABASE config for tenant {}, using default DataSource", tenantId);
                return defaultDataSource;
            }

            // Create a dedicated HikariDataSource for this tenant
            DataSource ds = createHikariDataSource(tenantId, config);
            log.info("Created dedicated DataSource for tenant {}: provider={}, host={}",
                    tenantId, config.getProviderType(), host);
            return ds;

        } catch (Exception e) {
            log.warn("Failed to resolve DATABASE config for tenant {}, using default: {}",
                    tenantId, e.getMessage());
            return defaultDataSource;
        }
    }

    /**
     * Create a HikariCP DataSource from provider configuration
     */
    private DataSource createHikariDataSource(Long tenantId, TenantInfrastructureConfig config) {
        Map<String, Object> pc = config.getProviderConfig();

        String host = (String) pc.get("host");
        int port = toInt(pc.getOrDefault("port", 5432));
        String database = (String) pc.getOrDefault("database", "platform_db");
        String username = (String) pc.get("username");
        String password = (String) pc.get("password");
        int maxPoolSize = toInt(pc.getOrDefault("maxPoolSize", 15));
        int minIdle = toInt(pc.getOrDefault("minIdle", 3));
        String sslMode = (String) pc.getOrDefault("sslMode",
                config.getProviderType().name().equals("ON_PREMISE") ? "disable" : "require");

        String jdbcUrl = String.format("jdbc:postgresql://%s:%d/%s?sslmode=%s",
                host, port, database, sslMode);

        HikariConfig hikariConfig = new HikariConfig();
        hikariConfig.setPoolName("tenant-" + tenantId + "-" + config.getProviderType());
        hikariConfig.setJdbcUrl(jdbcUrl);
        hikariConfig.setUsername(username);
        hikariConfig.setPassword(password);
        hikariConfig.setMaximumPoolSize(maxPoolSize);
        hikariConfig.setMinimumIdle(minIdle);
        hikariConfig.setIdleTimeout(300_000);      // 5 min idle timeout
        hikariConfig.setConnectionTimeout(30_000);  // 30 sec connection timeout
        hikariConfig.setMaxLifetime(1_800_000);     // 30 min max lifetime
        hikariConfig.setDriverClassName("org.postgresql.Driver");

        // Cloud-specific connection properties
        switch (config.getProviderType()) {
            case AWS -> {
                // AWS RDS specific: enable IAM auth if configured
                String iamAuth = (String) pc.get("iamAuth");
                if ("true".equalsIgnoreCase(iamAuth)) {
                    hikariConfig.addDataSourceProperty("useAwsIam", "true");
                }
            }
            case GCP -> {
                // Cloud SQL: instance connection name for Cloud SQL Proxy
                String instanceConnectionName = (String) pc.get("instanceConnectionName");
                if (instanceConnectionName != null) {
                    hikariConfig.addDataSourceProperty("cloudSqlInstance", instanceConnectionName);
                    hikariConfig.addDataSourceProperty("socketFactory",
                            "com.google.cloud.sql.postgres.SocketFactory");
                }
            }
            case AZURE -> {
                // Azure Database: nothing extra needed beyond SSL
            }
            default -> {
                // ON_PREMISE: no special config
            }
        }

        log.info("Creating HikariDataSource: pool={}, url={}, maxPool={}, minIdle={}",
                hikariConfig.getPoolName(), jdbcUrl, maxPoolSize, minIdle);

        return new HikariDataSource(hikariConfig);
    }

    private int toInt(Object value) {
        if (value instanceof Integer i) return i;
        if (value instanceof Number n) return n.intValue();
        if (value instanceof String s) return Integer.parseInt(s);
        return 0;
    }

    /**
     * Cached DataSource with expiration
     */
    private static class CachedDataSource {
        private final DataSource dataSource;
        private final long expiresAt;

        public CachedDataSource(DataSource dataSource, long expiresAt) {
            this.dataSource = dataSource;
            this.expiresAt = expiresAt;
        }

        public DataSource getDataSource() {
            return dataSource;
        }

        public boolean isExpired() {
            return System.currentTimeMillis() > expiresAt;
        }
    }
}
