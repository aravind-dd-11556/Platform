package com.platform.repository.infrastructure;

import com.platform.model.entity.infrastructure.InfrastructureLayer;
import com.platform.model.entity.infrastructure.ProviderType;
import com.platform.model.entity.infrastructure.TenantInfrastructureConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TenantInfrastructureConfigRepository extends JpaRepository<TenantInfrastructureConfig, Long> {

    /**
     * Find all configurations for a tenant
     */
    List<TenantInfrastructureConfig> findByTenantIdAndStatusNot(Long tenantId, String status);

    /**
     * Find all configurations for a tenant and specific layer
     */
    List<TenantInfrastructureConfig> findByTenantIdAndInfrastructureLayerAndStatusNot(
        Long tenantId,
        InfrastructureLayer layer,
        String status
    );

    /**
     * Find default configuration for a tenant and layer
     */
    Optional<TenantInfrastructureConfig> findByTenantIdAndInfrastructureLayerAndIsDefaultTrueAndStatusNot(
        Long tenantId,
        InfrastructureLayer layer,
        String status
    );

    /**
     * Find configuration by ID and tenant (for authorization)
     */
    Optional<TenantInfrastructureConfig> findByIdAndTenantIdAndStatusNot(
        Long id,
        Long tenantId,
        String status
    );

    /**
     * Find active configuration by tenant, layer, and provider
     */
    Optional<TenantInfrastructureConfig> findByTenantIdAndInfrastructureLayerAndProviderTypeAndIsActiveTrueAndStatusNot(
        Long tenantId,
        InfrastructureLayer layer,
        ProviderType providerType,
        String status
    );

    /**
     * Unset all defaults for a tenant and layer (called before setting a new default)
     */
    @Modifying
    @Query("UPDATE TenantInfrastructureConfig c SET c.isDefault = false, c.updatedAt = CURRENT_TIMESTAMP " +
           "WHERE c.tenantId = :tenantId AND c.infrastructureLayer = :layer AND c.status <> 'DELETED'")
    void unsetDefaultsForLayer(@Param("tenantId") Long tenantId, @Param("layer") InfrastructureLayer layer);

    /**
     * Count active configurations for a tenant and layer
     */
    Long countByTenantIdAndInfrastructureLayerAndIsActiveTrueAndStatusNot(
        Long tenantId,
        InfrastructureLayer layer,
        String status
    );

    /**
     * Find all active configurations for a given layer across all tenants.
     * Used by CloudEventConsumerManager to discover cloud messaging configs.
     */
    List<TenantInfrastructureConfig> findByInfrastructureLayerAndIsActiveTrueAndStatusNot(
        InfrastructureLayer layer,
        String status
    );
}
