package com.platform.repository.audit;

import com.platform.model.entity.AuditRetentionPolicy;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AuditRetentionPolicyRepository extends JpaRepository<AuditRetentionPolicy, Long> {
    Optional<AuditRetentionPolicy> findByTenantId(Long tenantId);
}
