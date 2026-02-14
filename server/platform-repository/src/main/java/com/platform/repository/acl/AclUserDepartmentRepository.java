package com.platform.repository.acl;

import com.platform.model.entity.AclUserDepartment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AclUserDepartmentRepository extends JpaRepository<AclUserDepartment, Long> {

    List<AclUserDepartment> findByTenantIdAndDepartmentId(Long tenantId, Long departmentId);

    List<AclUserDepartment> findByTenantIdAndUserId(Long tenantId, Long userId);

    Optional<AclUserDepartment> findByTenantIdAndUserIdAndDepartmentId(Long tenantId, Long userId, Long departmentId);

    void deleteByTenantIdAndUserIdAndDepartmentId(Long tenantId, Long userId, Long departmentId);

    List<Long> findUserIdsByTenantIdAndDepartmentId(Long tenantId, Long departmentId);
}
