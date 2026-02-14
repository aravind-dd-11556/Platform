package com.platform.repository.meta;

import com.platform.model.entity.MetaDashboard;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MetaDashboardRepository extends JpaRepository<MetaDashboard, Long> {

    // List all dashboards for tenant
    List<MetaDashboard> findAllByTenantIdAndEntityTypeAndStatusNot(
            Long tenantId, String entityType, String status);

    // Find by ID (tenant-scoped)
    Optional<MetaDashboard> findByIdAndTenantIdAndEntityTypeAndStatusNot(
            Long id, Long tenantId, String entityType, String status);

    // Check duplicate dashboard name
    boolean existsByTenantIdAndEntityTypeAndText01AndStatusNot(
            Long tenantId, String entityType, String name, String status);

    boolean existsByTenantIdAndEntityTypeAndText01AndIdNotAndStatusNot(
            Long tenantId, String entityType, String name, Long id, String status);

    // Accessible dashboards: public (bigint_02=1) OR owned by user (bigint_01=userId)
    @Query("SELECT d FROM MetaDashboard d WHERE d.tenantId = :tenantId AND d.entityType = 'DASHBOARD' " +
           "AND d.status <> :deletedStatus " +
           "AND (d.bigint02 = 1 OR d.bigint01 = :userId) ORDER BY d.id DESC")
    List<MetaDashboard> findAccessibleDashboards(
            @Param("tenantId") Long tenantId,
            @Param("userId") Long userId,
            @Param("deletedStatus") String deletedStatus);
}
