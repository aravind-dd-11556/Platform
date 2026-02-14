package com.platform.repository.acl;

import com.platform.model.entity.Site;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SiteRepository extends JpaRepository<Site, Long> {

    List<Site> findByOrgIdAndStatusNot(Long orgId, String status);

    Optional<Site> findByIdAndOrgIdAndStatusNot(Long id, Long orgId, String status);

    Optional<Site> findByIdAndTenantIdAndStatusNot(Long id, Long tenantId, String status);
}
