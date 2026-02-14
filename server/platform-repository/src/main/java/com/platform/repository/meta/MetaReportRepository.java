package com.platform.repository.meta;

import com.platform.model.entity.MetaReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MetaReportRepository extends JpaRepository<MetaReport, Long> {

    // List all reports for tenant
    List<MetaReport> findAllByTenantIdAndEntityTypeAndStatusNot(
            Long tenantId, String entityType, String status);

    // List reports by entity definition
    List<MetaReport> findAllByTenantIdAndEntityTypeAndBigint01AndStatusNot(
            Long tenantId, String entityType, Long entityDefinitionId, String status);

    // Find by ID (tenant-scoped)
    Optional<MetaReport> findByIdAndTenantIdAndEntityTypeAndStatusNot(
            Long id, Long tenantId, String entityType, String status);

    // Check duplicate report name
    boolean existsByTenantIdAndEntityTypeAndText01AndStatusNot(
            Long tenantId, String entityType, String name, String status);

    boolean existsByTenantIdAndEntityTypeAndText01AndIdNotAndStatusNot(
            Long tenantId, String entityType, String name, Long id, String status);

    // Accessible reports: public (bigint_03=1) OR owned by user (bigint_02=userId)
    @Query("SELECT r FROM MetaReport r WHERE r.tenantId = :tenantId AND r.entityType = 'REPORT' " +
           "AND r.status <> :deletedStatus " +
           "AND (r.bigint03 = 1 OR r.bigint02 = :userId) ORDER BY r.id DESC")
    List<MetaReport> findAccessibleReports(
            @Param("tenantId") Long tenantId,
            @Param("userId") Long userId,
            @Param("deletedStatus") String deletedStatus);
}
