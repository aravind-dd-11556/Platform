package com.platform.repository.acl;

import com.platform.model.entity.Organization;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OrganizationRepository extends JpaRepository<Organization, Long> {

    List<Organization> findByTenantIdAndStatusNot(Long tenantId, String status);

    Optional<Organization> findByIdAndTenantIdAndStatusNot(Long id, Long tenantId, String status);

    boolean existsByTenantIdAndName(Long tenantId, String name);

    List<Organization> findByTenantIdAndParentOrgIdAndStatusNot(Long tenantId, Long parentOrgId, String status);
}
