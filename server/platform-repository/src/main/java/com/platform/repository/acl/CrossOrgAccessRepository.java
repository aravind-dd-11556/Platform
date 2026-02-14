package com.platform.repository.acl;

import com.platform.model.entity.CrossOrgAccess;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CrossOrgAccessRepository extends JpaRepository<CrossOrgAccess, Long> {

    List<CrossOrgAccess> findByTenantIdAndStatusNot(Long tenantId, String status);

    Optional<CrossOrgAccess> findByIdAndTenantIdAndStatusNot(Long id, Long tenantId, String status);
}
