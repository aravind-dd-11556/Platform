package com.platform.repository.acl;

import com.platform.model.entity.AclTeamMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AclTeamMemberRepository extends JpaRepository<AclTeamMember, Long> {

    List<AclTeamMember> findByTenantIdAndTeamId(Long tenantId, Long teamId);

    List<AclTeamMember> findByTenantIdAndUserId(Long tenantId, Long userId);

    Optional<AclTeamMember> findByTenantIdAndTeamIdAndUserId(Long tenantId, Long teamId, Long userId);

    void deleteByTenantIdAndTeamIdAndUserId(Long tenantId, Long teamId, Long userId);

    @Query("SELECT m.userId FROM AclTeamMember m WHERE m.tenantId = :tenantId AND m.teamId = :teamId")
    List<Long> findUserIdsByTenantIdAndTeamId(Long tenantId, Long teamId);
}
