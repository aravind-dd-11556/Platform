package com.platform.repository.meta;

import com.platform.model.entity.MetaValidationRule;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MetaValidationRuleRepository extends JpaRepository<MetaValidationRule, Long> {

    Page<MetaValidationRule> findByTenantIdAndStatusNot(Long tenantId, String status, Pageable pageable);

    List<MetaValidationRule> findAllByTenantIdAndBigint01AndBigint04AndStatusNot(
            Long tenantId, Long entityDefinitionId, Long isActive, String status);

    Optional<MetaValidationRule> findByIdAndTenantIdAndStatusNot(Long id, Long tenantId, String status);

    boolean existsByTenantIdAndBigint01AndText01AndStatusNot(
            Long tenantId, Long entityDefinitionId, String name, String status);

    boolean existsByTenantIdAndBigint01AndText01AndIdNotAndStatusNot(
            Long tenantId, Long entityDefinitionId, String name, Long id, String status);
}
