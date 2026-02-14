package com.platform.repository.acl;

import com.platform.model.entity.AclFieldPermission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AclFieldPermissionRepository extends JpaRepository<AclFieldPermission, Long> {

    List<AclFieldPermission> findByTenantIdAndEntityIdAndRoleId(Long tenantId, Long entityId, Long roleId);

    List<AclFieldPermission> findByTenantIdAndEntityIdAndRoleIdIn(Long tenantId, Long entityId, List<Long> roleIds);

    List<AclFieldPermission> findByTenantIdAndEntityId(Long tenantId, Long entityId);

    Optional<AclFieldPermission> findByTenantIdAndEntityIdAndFieldIdAndRoleId(
            Long tenantId, Long entityId, Long fieldId, Long roleId);

    void deleteByTenantIdAndEntityIdAndFieldIdAndRoleId(
            Long tenantId, Long entityId, Long fieldId, Long roleId);
}
