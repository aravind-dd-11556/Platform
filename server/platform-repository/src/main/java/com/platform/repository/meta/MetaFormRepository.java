package com.platform.repository.meta;

import com.platform.model.entity.MetaForm;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MetaFormRepository extends JpaRepository<MetaForm, Long> {

    // List all forms for tenant
    List<MetaForm> findAllByTenantIdAndEntityTypeAndStatusNot(
            Long tenantId, String entityType, String status);

    // Find by ID (tenant-scoped)
    Optional<MetaForm> findByIdAndTenantIdAndEntityTypeAndStatusNot(
            Long id, Long tenantId, String entityType, String status);

    // Check duplicate form name
    boolean existsByTenantIdAndEntityTypeAndText01AndStatusNot(
            Long tenantId, String entityType, String name, String status);

    boolean existsByTenantIdAndEntityTypeAndText01AndIdNotAndStatusNot(
            Long tenantId, String entityType, String name, Long id, String status);

    // Find by slug (for public access — no tenant filter, globally unique slug)
    @Query("SELECT f FROM MetaForm f WHERE f.text08 = :slug AND f.status <> :deletedStatus")
    Optional<MetaForm> findBySlug(
            @Param("slug") String slug,
            @Param("deletedStatus") String deletedStatus);

    // Accessible forms: public (bigint_04=1) OR owned by user (bigint_02=userId)
    @Query("SELECT f FROM MetaForm f WHERE f.tenantId = :tenantId AND f.entityType = 'FORM' " +
           "AND f.status <> :deletedStatus " +
           "AND (f.bigint04 = 1 OR f.bigint02 = :userId) ORDER BY f.id DESC")
    List<MetaForm> findAccessibleForms(
            @Param("tenantId") Long tenantId,
            @Param("userId") Long userId,
            @Param("deletedStatus") String deletedStatus);

    // Atomic increment response count
    @Modifying
    @Query("UPDATE MetaForm f SET f.bigint06 = COALESCE(f.bigint06, 0) + 1 WHERE f.id = :id")
    void incrementResponseCount(@Param("id") Long id);
}
