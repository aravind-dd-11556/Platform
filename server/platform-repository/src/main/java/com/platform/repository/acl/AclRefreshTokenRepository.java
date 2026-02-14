package com.platform.repository.acl;

import com.platform.model.entity.AclRefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AclRefreshTokenRepository extends JpaRepository<AclRefreshToken, Long> {

    Optional<AclRefreshToken> findByTokenHash(String tokenHash);

    @Modifying
    @Query("UPDATE AclRefreshToken t SET t.revoked = true, t.revokedAt = :now " +
           "WHERE t.familyId = :familyId AND t.revoked = false")
    int revokeAllByFamilyId(@Param("familyId") UUID familyId, @Param("now") Instant now);

    @Modifying
    @Query("UPDATE AclRefreshToken t SET t.revoked = true, t.revokedAt = :now " +
           "WHERE t.userId = :userId AND t.tenantId = :tenantId AND t.revoked = false")
    int revokeAllByUserIdAndTenantId(@Param("userId") Long userId,
                                      @Param("tenantId") Long tenantId,
                                      @Param("now") Instant now);

    @Modifying
    @Query("DELETE FROM AclRefreshToken t WHERE t.expiresAt < :cutoff")
    int deleteExpiredBefore(@Param("cutoff") Instant cutoff);
}
