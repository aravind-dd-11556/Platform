package com.platform.repository.acl;

import com.platform.model.entity.AclUserRole;
import com.platform.model.entity.AclUserRoleId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AclUserRoleRepository extends JpaRepository<AclUserRole, AclUserRoleId> {

    List<AclUserRole> findByIdUserIdAndIdTenantId(Long userId, Long tenantId);

    void deleteByIdUserIdAndIdRoleIdAndIdTenantId(Long userId, Long roleId, Long tenantId);
}
