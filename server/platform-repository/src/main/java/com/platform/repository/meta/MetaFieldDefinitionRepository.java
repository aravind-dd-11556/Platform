package com.platform.repository.meta;

import com.platform.model.entity.MetaFieldDefinition;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MetaFieldDefinitionRepository extends JpaRepository<MetaFieldDefinition, Long> {

    Page<MetaFieldDefinition> findByTenantIdAndBigint02AndStatusNot(
            Long tenantId, Long entityDefinitionId, String status, Pageable pageable);

    List<MetaFieldDefinition> findAllByTenantIdAndBigint02AndStatusNot(
            Long tenantId, Long entityDefinitionId, String status);

    Optional<MetaFieldDefinition> findByIdAndTenantIdAndBigint02AndStatusNot(
            Long id, Long tenantId, Long entityDefinitionId, String status);

    boolean existsByTenantIdAndBigint02AndText01AndStatusNot(
            Long tenantId, Long entityDefinitionId, String name, String status);

    boolean existsByTenantIdAndBigint02AndText01AndIdNotAndStatusNot(
            Long tenantId, Long entityDefinitionId, String name, Long id, String status);
}
