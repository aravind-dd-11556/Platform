package com.platform.repository.acl;

import com.platform.model.entity.UserOrganization;
import com.platform.model.entity.UserOrganizationId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserOrganizationRepository extends JpaRepository<UserOrganization, UserOrganizationId> {

    List<UserOrganization> findByIdOrgId(Long orgId);

    List<UserOrganization> findByIdUserId(Long userId);
}
