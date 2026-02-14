package com.platform.service.infrastructure.database;

import com.platform.common.context.TenantContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.datasource.lookup.AbstractRoutingDataSource;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Multi-tenant DataSource routing.
 *
 * Intercepts every JDBC connection request and delegates to the correct
 * PostgreSQL instance based on the current tenant's DATABASE infrastructure
 * configuration:
 *
 *   Tenant on AWS  → AWS RDS PostgreSQL
 *   Tenant on GCP  → Cloud SQL PostgreSQL
 *   Tenant on Azure → Azure Database for PostgreSQL
 *   Default/ON_PREMISE → application.yml PostgreSQL
 *
 * All targets run the identical schema (Flyway migrations).
 * The routing is transparent — JPA repositories, native queries, and
 * Hibernate all work without any code changes.
 */
@Slf4j
public class TenantRoutingDataSource extends AbstractRoutingDataSource {

    private final DatabaseConnectionFactory connectionFactory;

    public TenantRoutingDataSource(DataSource defaultDataSource,
                                    DatabaseConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
        // Set the default target — used when no tenant context or fallback
        setDefaultTargetDataSource(defaultDataSource);
        // Empty map — we resolve dynamically via getConnection() override
        setTargetDataSources(java.util.Map.of());
        afterPropertiesSet();
    }

    /**
     * Called by AbstractRoutingDataSource to determine which DataSource to use.
     * Returns null to trigger default DataSource; otherwise returns the lookup key.
     *
     * However, since our DataSources are created dynamically (not from a static map),
     * we override getConnection() directly instead of relying on the lookup map.
     */
    @Override
    protected Object determineCurrentLookupKey() {
        // We use getConnection() override instead of lookup-key approach
        // because tenant DataSources are created lazily by DatabaseConnectionFactory
        return null;
    }

    /**
     * Override getConnection() to route to the correct DataSource per tenant.
     * This bypasses the static targetDataSources map and delegates to
     * DatabaseConnectionFactory which manages per-tenant HikariCP pools.
     */
    @Override
    public Connection getConnection() throws SQLException {
        DataSource resolved = resolveDataSource();
        return resolved.getConnection();
    }

    @Override
    public Connection getConnection(String username, String password) throws SQLException {
        DataSource resolved = resolveDataSource();
        return resolved.getConnection(username, password);
    }

    /**
     * Resolve the DataSource for the current tenant.
     * Falls back to default if no tenant context or no DATABASE config.
     */
    private DataSource resolveDataSource() {
        Long tenantId = TenantContext.getTenantId();
        if (tenantId == null) {
            log.trace("No TenantContext — using default DataSource");
            return determineTargetDataSource();
        }

        DataSource ds = connectionFactory.getDataSource(tenantId);
        if (ds != null) {
            log.trace("Resolved DataSource for tenant {}", tenantId);
            return ds;
        }

        log.trace("No dedicated DataSource for tenant {} — using default", tenantId);
        return determineTargetDataSource();
    }
}
