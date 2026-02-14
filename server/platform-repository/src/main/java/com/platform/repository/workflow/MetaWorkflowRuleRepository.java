package com.platform.repository.workflow;

import com.platform.model.entity.MetaWorkflowRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MetaWorkflowRuleRepository extends JpaRepository<MetaWorkflowRule, Long> {

    // Rule engine lookup: active rules for entity + trigger type
    List<MetaWorkflowRule> findAllByTenantIdAndEntityTypeAndBigint01AndText02AndBigint04AndStatusNot(
            Long tenantId, String entityType, Long entityDefId, String triggerType, Long isActive, String status);

    // All rules for an entity
    List<MetaWorkflowRule> findAllByTenantIdAndEntityTypeAndBigint01AndStatusNot(
            Long tenantId, String entityType, Long entityDefId, String status);

    // All rules (tenant-scoped)
    List<MetaWorkflowRule> findAllByTenantIdAndEntityTypeAndStatusNot(
            Long tenantId, String entityType, String status);

    // All rules for a workflow, ordered by sort order
    List<MetaWorkflowRule> findAllByTenantIdAndEntityTypeAndBigint02AndStatusNotOrderByBigint03Asc(
            Long tenantId, String entityType, Long workflowId, String status);

    // Single rule by ID + tenant
    Optional<MetaWorkflowRule> findByIdAndTenantIdAndEntityTypeAndStatusNot(
            Long id, Long tenantId, String entityType, String status);

    // All scheduled active rules (cross-tenant, for scheduler)
    List<MetaWorkflowRule> findAllByEntityTypeAndText02AndBigint04AndStatusNot(
            String entityType, String triggerType, Long isActive, String status);

    // Check duplicate name within entity
    boolean existsByTenantIdAndEntityTypeAndBigint01AndText01AndStatusNot(
            Long tenantId, String entityType, Long entityDefId, String name, String status);

    // Check duplicate name excluding current rule (for update)
    boolean existsByTenantIdAndEntityTypeAndBigint01AndText01AndIdNotAndStatusNot(
            Long tenantId, String entityType, Long entityDefId, String name, Long id, String status);
}
