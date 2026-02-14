package com.platform.repository.workflow;

import com.platform.model.entity.DataApproval;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DataApprovalRepository extends JpaRepository<DataApproval, Long> {

    // Pending approvals for a specific user
    List<DataApproval> findAllByTenantIdAndBigint03AndText01AndStatusNot(
            Long tenantId, Long approverUserId, String approvalStatus, String deletedStatus);

    // All approvals for a record
    Page<DataApproval> findAllByTenantIdAndEntityIdAndBigint02AndStatusNot(
            Long tenantId, Long entityId, Long recordId, String status, Pageable pageable);

    // Single approval by ID + tenant
    Optional<DataApproval> findByIdAndTenantIdAndStatusNot(
            Long id, Long tenantId, String status);

    // Approvals by current approver + approval status (for pending approvals)
    List<DataApproval> findByTenantIdAndBigint03AndText01AndStatusNot(
            Long tenantId, Long approverUserId, String approvalStatus, String deletedStatus);

    // Approvals requested by a specific user
    List<DataApproval> findByTenantIdAndBigint04AndStatusNot(
            Long tenantId, Long requestedByUserId, String deletedStatus);

    // Approvals by chain status (for escalation scheduler)
    List<DataApproval> findByText07AndStatusNot(String chainStatus, String deletedStatus);
}
