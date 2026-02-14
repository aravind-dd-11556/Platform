package com.platform.repository.acl;

import com.platform.model.entity.AclDepartment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AclDepartmentRepository extends JpaRepository<AclDepartment, Long> {

    List<AclDepartment> findByTenantIdAndStatusNot(Long tenantId, String status);

    List<AclDepartment> findByTenantIdAndParentDepartmentIdAndStatusNot(Long tenantId, Long parentId, String status);

    Optional<AclDepartment> findByIdAndTenantIdAndStatusNot(Long id, Long tenantId, String status);

    boolean existsByTenantIdAndDepartmentCode(Long tenantId, String code);
}
