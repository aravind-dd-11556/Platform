package com.platform.repository.workflow;

import com.platform.model.entity.DataWorkflowInstance;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DataWorkflowInstanceRepository extends JpaRepository<DataWorkflowInstance, Long> {

    // Execution history for a rule/workflow
    Page<DataWorkflowInstance> findAllByTenantIdAndBigint01AndStatusNot(
            Long tenantId, Long ruleOrWorkflowId, String status, Pageable pageable);

    // Active instances for a record
    List<DataWorkflowInstance> findAllByTenantIdAndBigint02AndText01(
            Long tenantId, Long recordId, String instanceStatus);

    // Single instance by ID + tenant
    Optional<DataWorkflowInstance> findByIdAndTenantIdAndStatusNot(
            Long id, Long tenantId, String status);
}
