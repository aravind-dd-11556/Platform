package com.platform.repository.enterprise;

import com.platform.model.entity.enterprise.PortalUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PortalUserRepository extends JpaRepository<PortalUser, Long> {

    Optional<PortalUser> findByIdAndTenantIdAndStatusNot(Long id, Long tenantId, String status);

    Optional<PortalUser> findByPortalIdAndUserIdAndStatusNot(Long portalId, Long userId, String status);

    List<PortalUser> findAllByPortalIdAndStatusNot(Long portalId, String status);

    List<PortalUser> findAllByUserIdAndStatusNot(Long userId, String status);

    boolean existsByPortalIdAndUserIdAndStatusNot(Long portalId, Long userId, String status);
}
