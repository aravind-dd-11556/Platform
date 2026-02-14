package com.platform.repository.enterprise;

import com.platform.model.entity.enterprise.SandboxConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SandboxConfigRepository extends JpaRepository<SandboxConfig, Long> {

    Optional<SandboxConfig> findByIdAndTenantIdAndStatusNot(Long id, Long tenantId, String status);

    Optional<SandboxConfig> findBySandboxIdAndConfigKeyAndStatusNot(Long sandboxId, String configKey, String status);

    List<SandboxConfig> findAllBySandboxIdAndStatusNot(Long sandboxId, String status);

    boolean existsBySandboxIdAndConfigKeyAndStatusNot(Long sandboxId, String configKey, String status);
}
