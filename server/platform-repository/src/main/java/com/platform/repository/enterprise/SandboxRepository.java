package com.platform.repository.enterprise;

import com.platform.model.entity.enterprise.Sandbox;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface SandboxRepository extends JpaRepository<Sandbox, Long> {

    Optional<Sandbox> findByIdAndTenantIdAndStatusNot(Long id, Long tenantId, String status);

    Optional<Sandbox> findBySandboxSlugAndTenantIdAndStatusNot(String sandboxSlug, Long tenantId, String status);

    List<Sandbox> findAllByTenantIdAndStatusNot(Long tenantId, String status);

    List<Sandbox> findAllByOrganizationIdAndStatusNot(Long organizationId, String status);

    @Query("SELECT s FROM Sandbox s WHERE s.isActive = true AND s.expiresAt < :currentDate AND s.status <> 'DELETED'")
    List<Sandbox> findExpiringSandboxes(@Param("currentDate") Instant currentDate);

    @Query("SELECT s FROM Sandbox s WHERE s.autoResetEnabled = true AND s.isActive = true AND s.status <> 'DELETED' AND (s.lastResetAt IS NULL OR s.lastResetAt < :resetThreshold)")
    List<Sandbox> findSandboxesNeedingReset(@Param("resetThreshold") Instant resetThreshold);

    boolean existsBySandboxSlugAndTenantIdAndStatusNot(String sandboxSlug, Long tenantId, String status);
}
