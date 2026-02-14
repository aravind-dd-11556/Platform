package com.platform.repository.meta;

import com.platform.model.entity.MetaView;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MetaViewRepository extends JpaRepository<MetaView, Long> {

    // List all views for an entity
    List<MetaView> findAllByTenantIdAndEntityTypeAndBigint01AndStatusNot(
            Long tenantId, String entityType, Long entityDefinitionId, String status);

    // Find by ID (tenant-scoped)
    Optional<MetaView> findByIdAndTenantIdAndEntityTypeAndStatusNot(
            Long id, Long tenantId, String entityType, String status);

    // Check duplicate view name within entity
    boolean existsByTenantIdAndEntityTypeAndBigint01AndText01AndStatusNot(
            Long tenantId, String entityType, Long entityDefinitionId, String name, String status);

    boolean existsByTenantIdAndEntityTypeAndBigint01AndText01AndIdNotAndStatusNot(
            Long tenantId, String entityType, Long entityDefinitionId, String name, Long id, String status);

    // Find default view for an entity (bigint_03 = isDefault = 1)
    Optional<MetaView> findByTenantIdAndEntityTypeAndBigint01AndBigint03AndStatusNot(
            Long tenantId, String entityType, Long entityDefinitionId, Long isDefault, String status);

    // Accessible views: public (bigint_04=1) OR owned by user (bigint_02=userId)
    @Query("SELECT v FROM MetaView v WHERE v.tenantId = :tenantId AND v.entityType = 'VIEW' " +
           "AND v.bigint01 = :entityDefId AND v.status <> :deletedStatus " +
           "AND (v.bigint04 = 1 OR v.bigint02 = :userId) ORDER BY v.bigint05 ASC NULLS LAST, v.id ASC")
    List<MetaView> findAccessibleViews(
            @Param("tenantId") Long tenantId,
            @Param("entityDefId") Long entityDefId,
            @Param("userId") Long userId,
            @Param("deletedStatus") String deletedStatus);
}
