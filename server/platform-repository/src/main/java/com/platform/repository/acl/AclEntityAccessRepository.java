package com.platform.repository.acl;

import com.platform.model.entity.AclEntityAccess;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AclEntityAccessRepository extends JpaRepository<AclEntityAccess, Long> {

    // Existing methods (used by EntityAccessService)
    List<AclEntityAccess> findByTenantIdAndEntityIdAndUserId(Long tenantId, Long entityId, Long userId);

    List<AclEntityAccess> findByTenantIdAndEntityIdAndRoleIdIn(Long tenantId, Long entityId, List<Long> roleIds);

    // Entity-level rules (recordId IS NULL)
    List<AclEntityAccess> findByTenantIdAndEntityIdAndUserIdAndRecordIdIsNull(
            Long tenantId, Long entityId, Long userId);

    List<AclEntityAccess> findByTenantIdAndEntityIdAndRoleIdInAndRecordIdIsNull(
            Long tenantId, Long entityId, List<Long> roleIds);

    // Record-level rules (specific record)
    List<AclEntityAccess> findByTenantIdAndEntityIdAndRecordIdAndUserId(
            Long tenantId, Long entityId, Long recordId, Long userId);

    List<AclEntityAccess> findByTenantIdAndEntityIdAndRecordIdAndRoleIdIn(
            Long tenantId, Long entityId, Long recordId, List<Long> roleIds);

    // Granted record IDs for list-view filtering
    @Query("SELECT ea.recordId FROM AclEntityAccess ea WHERE ea.tenantId = :tenantId " +
            "AND ea.entityId = :entityId AND ea.userId = :userId " +
            "AND ea.recordId IS NOT NULL AND ea.accessType = 'ALLOW'")
    List<Long> findGrantedRecordIdsForUser(@Param("tenantId") Long tenantId,
                                            @Param("entityId") Long entityId,
                                            @Param("userId") Long userId);

    @Query("SELECT ea.recordId FROM AclEntityAccess ea WHERE ea.tenantId = :tenantId " +
            "AND ea.entityId = :entityId AND ea.roleId IN :roleIds " +
            "AND ea.recordId IS NOT NULL AND ea.accessType = 'ALLOW'")
    List<Long> findGrantedRecordIdsForRoles(@Param("tenantId") Long tenantId,
                                             @Param("entityId") Long entityId,
                                             @Param("roleIds") List<Long> roleIds);

    // For record sharing management
    List<AclEntityAccess> findByTenantIdAndEntityIdAndRecordId(
            Long tenantId, Long entityId, Long recordId);
}
