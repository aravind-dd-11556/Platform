package com.platform.repository.acl;

import com.platform.model.entity.AclTeam;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AclTeamRepository extends JpaRepository<AclTeam, Long> {

    List<AclTeam> findByTenantIdAndStatusNot(Long tenantId, String status);

    Optional<AclTeam> findByIdAndTenantIdAndStatusNot(Long id, Long tenantId, String status);

    boolean existsByTenantIdAndName(Long tenantId, String name);
}
