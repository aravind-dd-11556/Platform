package com.platform.repository.enterprise;

import com.platform.model.entity.enterprise.PortalFeatureAccess;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PortalFeatureAccessRepository extends JpaRepository<PortalFeatureAccess, Long> {

    Optional<PortalFeatureAccess> findByIdAndTenantIdAndStatusNot(Long id, Long tenantId, String status);

    Optional<PortalFeatureAccess> findByPortalIdAndFeatureCodeAndStatusNot(Long portalId, String featureCode, String status);

    List<PortalFeatureAccess> findAllByPortalIdAndStatusNot(Long portalId, String status);

    boolean existsByPortalIdAndFeatureCodeAndStatusNot(Long portalId, String featureCode, String status);
}
