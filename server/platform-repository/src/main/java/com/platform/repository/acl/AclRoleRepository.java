package com.platform.repository.acl;

import com.platform.model.entity.AclRole;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AclRoleRepository extends JpaRepository<AclRole, Long> {

    Optional<AclRole> findByRoleNameAndTenantIdAndStatusNot(String roleName, Long tenantId, String status);

    Optional<AclRole> findByIdAndTenantIdAndStatusNot(Long id, Long tenantId, String status);

    Page<AclRole> findByTenantIdAndStatusNot(Long tenantId, String status, Pageable pageable);

    List<AclRole> findAllByTenantIdAndStatusNot(Long tenantId, String status);

    boolean existsByRoleNameAndTenantId(String roleName, Long tenantId);
}
