package com.platform.repository.acl;

import com.platform.model.entity.SamlConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SamlConfigRepository extends JpaRepository<SamlConfig, Long> {

    Optional<SamlConfig> findByTenantId(Long tenantId);
}
