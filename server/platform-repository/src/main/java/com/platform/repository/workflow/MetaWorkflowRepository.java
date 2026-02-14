package com.platform.repository.workflow;

import com.platform.model.entity.MetaWorkflow;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MetaWorkflowRepository extends JpaRepository<MetaWorkflow, Long> {

    // All workflows (tenant-scoped)
    List<MetaWorkflow> findAllByTenantIdAndEntityTypeAndStatusNot(
            Long tenantId, String entityType, String status);

    // Workflows for an entity
    List<MetaWorkflow> findAllByTenantIdAndEntityTypeAndBigint01AndStatusNot(
            Long tenantId, String entityType, Long entityDefId, String status);

    // Single workflow by ID + tenant
    Optional<MetaWorkflow> findByIdAndTenantIdAndEntityTypeAndStatusNot(
            Long id, Long tenantId, String entityType, String status);

    // Check duplicate name
    boolean existsByTenantIdAndEntityTypeAndText01AndStatusNot(
            Long tenantId, String entityType, String name, String status);

    // Check duplicate name excluding current (for update)
    boolean existsByTenantIdAndEntityTypeAndText01AndIdNotAndStatusNot(
            Long tenantId, String entityType, String name, Long id, String status);
}
