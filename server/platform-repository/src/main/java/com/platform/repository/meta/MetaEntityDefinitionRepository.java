package com.platform.repository.meta;

import com.platform.model.entity.MetaEntityDefinition;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MetaEntityDefinitionRepository extends JpaRepository<MetaEntityDefinition, Long> {

    Page<MetaEntityDefinition> findByTenantIdAndStatusNot(Long tenantId, String status, Pageable pageable);

    Optional<MetaEntityDefinition> findByIdAndTenantIdAndStatusNot(Long id, Long tenantId, String status);

    boolean existsByTenantIdAndText01AndStatusNot(Long tenantId, String name, String status);

    boolean existsByTenantIdAndText01AndIdNotAndStatusNot(Long tenantId, String name, Long id, String status);

    // Phase 5: find entity by name (text_01 = name)
    Optional<MetaEntityDefinition> findByTenantIdAndText01AndStatusNot(Long tenantId, String name, String status);
}
