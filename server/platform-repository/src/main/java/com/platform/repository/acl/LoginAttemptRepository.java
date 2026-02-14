package com.platform.repository.acl;

import com.platform.model.entity.LoginAttempt;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface LoginAttemptRepository extends JpaRepository<LoginAttempt, Long> {

    long countByTenantIdAndUsernameAndSuccessAndAttemptedAtAfter(
            Long tenantId, String username, boolean success, Instant since);

    Page<LoginAttempt> findByTenantIdOrderByAttemptedAtDesc(Long tenantId, Pageable pageable);

    @Modifying
    @Query(value = "DELETE FROM login_attempt WHERE tenant_id = :tenantId AND attempted_at < :cutoff",
           nativeQuery = true)
    int deleteByTenantIdAndAttemptedAtBefore(@Param("tenantId") Long tenantId,
                                              @Param("cutoff") Instant cutoff);

    @Query(value = "SELECT username, COUNT(*) as fail_count FROM login_attempt " +
                   "WHERE tenant_id = :tenantId AND success = false AND attempted_at >= :since " +
                   "GROUP BY username HAVING COUNT(*) >= :threshold ORDER BY fail_count DESC",
           nativeQuery = true)
    List<Object[]> findTopFailedUsernamesSince(@Param("tenantId") Long tenantId,
                                                @Param("since") Instant since,
                                                @Param("threshold") int threshold);
}
