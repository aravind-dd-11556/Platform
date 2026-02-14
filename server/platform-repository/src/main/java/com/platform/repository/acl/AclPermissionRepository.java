package com.platform.repository.acl;

import com.platform.model.entity.AclPermission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AclPermissionRepository extends JpaRepository<AclPermission, Long> {

    Optional<AclPermission> findByPermissionNameAndResourceTypeAndAction(
            String permissionName, String resourceType, String action);

    List<AclPermission> findByResourceType(String resourceType);
}
