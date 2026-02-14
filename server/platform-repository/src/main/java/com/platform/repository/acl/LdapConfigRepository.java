package com.platform.repository.acl;

import com.platform.model.entity.LdapConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface LdapConfigRepository extends JpaRepository<LdapConfig, Long> {

    Optional<LdapConfig> findByTenantId(Long tenantId);
}
