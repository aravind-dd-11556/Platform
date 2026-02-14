package com.platform.repository.enterprise;

import com.platform.model.entity.enterprise.Portal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PortalRepository extends JpaRepository<Portal, Long> {

    Optional<Portal> findByIdAndTenantIdAndStatusNot(Long id, Long tenantId, String status);

    Optional<Portal> findByPortalSlugAndTenantIdAndStatusNot(String portalSlug, Long tenantId, String status);

    Optional<Portal> findByCustomDomainAndStatusNot(String customDomain, String status);

    List<Portal> findAllByTenantIdAndStatusNot(Long tenantId, String status);

    List<Portal> findAllByOrganizationIdAndStatusNot(Long organizationId, String status);

    boolean existsByPortalSlugAndTenantIdAndStatusNot(String portalSlug, Long tenantId, String status);

    boolean existsByCustomDomainAndStatusNot(String customDomain, String status);
}
