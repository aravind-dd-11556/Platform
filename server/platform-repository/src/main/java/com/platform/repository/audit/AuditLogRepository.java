package com.platform.repository.audit;

import com.platform.model.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long>,
        JpaSpecificationExecutor<AuditLog> {

    @Query("SELECT a.action, COUNT(a) FROM AuditLog a WHERE a.tenantId = :tenantId " +
           "AND a.createdAt >= :since GROUP BY a.action ORDER BY COUNT(a) DESC")
    List<Object[]> countByActionSince(@Param("tenantId") Long tenantId, @Param("since") Instant since);

    @Query("SELECT a.category, COUNT(a) FROM AuditLog a WHERE a.tenantId = :tenantId " +
           "AND a.createdAt >= :since GROUP BY a.category")
    List<Object[]> countByCategorySince(@Param("tenantId") Long tenantId, @Param("since") Instant since);

    @Query("SELECT a.userId, a.username, COUNT(a) FROM AuditLog a WHERE a.tenantId = :tenantId " +
           "AND a.createdAt >= :since GROUP BY a.userId, a.username ORDER BY COUNT(a) DESC")
    List<Object[]> countByUserSince(@Param("tenantId") Long tenantId, @Param("since") Instant since);

    long countByTenantIdAndUserIdAndActionAndCreatedAtAfter(
            Long tenantId, Long userId, String action, Instant since);

    @Modifying
    @Query(value = "DELETE FROM audit_log WHERE tenant_id = :tenantId AND created_at < :cutoff",
           nativeQuery = true)
    int deleteOlderThan(@Param("tenantId") Long tenantId, @Param("cutoff") Instant cutoff);

    @Modifying
    @Query("UPDATE AuditLog a SET a.username = 'ANONYMIZED', a.userId = null " +
           "WHERE a.tenantId = :tenantId AND a.userId = :userId")
    int anonymizeByUser(@Param("tenantId") Long tenantId, @Param("userId") Long userId);
}
