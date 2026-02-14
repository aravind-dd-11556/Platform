package com.platform.repository.acl;

import com.platform.model.entity.AclUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AclUserRepository extends JpaRepository<AclUser, Long> {

    // EntityGraph used for authentication path — JOIN fetches roles+permissions in one query
    // instead of N+1 queries from EAGER loading. Without this, every auth check would fire
    // separate SELECT statements for each user's roles and each role's permissions.
    @EntityGraph(attributePaths = {"roles", "roles.permissions"})
    Optional<AclUser> findByUsernameAndTenantIdAndStatusNot(String username, Long tenantId, String status);

    @EntityGraph(attributePaths = {"roles", "roles.permissions"})
    Optional<AclUser> findByEmailAndTenantIdAndStatusNot(String email, Long tenantId, String status);

    Optional<AclUser> findByIdAndTenantIdAndStatusNot(Long id, Long tenantId, String status);

    Page<AclUser> findByTenantIdAndStatusNot(Long tenantId, String status, Pageable pageable);

    boolean existsByUsernameAndTenantId(String username, Long tenantId);

    boolean existsByEmailAndTenantId(String email, Long tenantId);

    long countByTenantIdAndStatusNot(Long tenantId, String status);
}
