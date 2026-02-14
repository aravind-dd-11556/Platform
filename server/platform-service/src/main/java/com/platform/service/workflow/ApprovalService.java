package com.platform.service.workflow;

import com.platform.common.constants.StatusConstants;
import com.platform.common.context.TenantContext;
import com.platform.common.exception.EntityNotFoundException;
import com.platform.model.dto.workflow.ApprovalResponse;
import com.platform.model.entity.DataApproval;
import com.platform.repository.workflow.DataApprovalRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class ApprovalService {

    private final DataApprovalRepository approvalRepository;

    public List<ApprovalResponse> getPendingApprovals(Long tenantId, Long userId) {
        List<DataApproval> approvals = approvalRepository
                .findAllByTenantIdAndBigint03AndText01AndStatusNot(
                        tenantId, userId, "PENDING", StatusConstants.DELETED);
        return approvals.stream().map(this::toResponse).toList();
    }

    public ApprovalResponse approve(Long approvalId, String comments) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        DataApproval approval = findApproval(approvalId, tenantId);

        approval.setApprovalStatus("APPROVED");
        approval.setComments(comments);
        approval.setRespondedAtEpoch(Instant.now().toEpochMilli());
        approvalRepository.save(approval);

        log.info("Approval {} approved for record {} in entity {}",
                approvalId, approval.getRecordId(), approval.getEntityId());

        return toResponse(approval);
    }

    public ApprovalResponse reject(Long approvalId, String comments) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        DataApproval approval = findApproval(approvalId, tenantId);

        approval.setApprovalStatus("REJECTED");
        approval.setComments(comments);
        approval.setRespondedAtEpoch(Instant.now().toEpochMilli());
        approvalRepository.save(approval);

        log.info("Approval {} rejected for record {} in entity {}",
                approvalId, approval.getRecordId(), approval.getEntityId());

        return toResponse(approval);
    }

    @Transactional(readOnly = true)
    public Page<ApprovalResponse> getApprovalsForRecord(Long entityId, Long recordId,
                                                        int page, int size) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        return approvalRepository
                .findAllByTenantIdAndEntityIdAndBigint02AndStatusNot(
                        tenantId, entityId, recordId, StatusConstants.DELETED,
                        PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")))
                .map(this::toResponse);
    }

    private DataApproval findApproval(Long approvalId, Long tenantId) {
        return approvalRepository.findByIdAndTenantIdAndStatusNot(
                        approvalId, tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("Approval", approvalId));
    }

    private ApprovalResponse toResponse(DataApproval approval) {
        return ApprovalResponse.builder()
                .id(approval.getId())
                .entityId(approval.getEntityId())
                .recordId(approval.getRecordId())
                .approverUserId(approval.getApproverUserId())
                .requestedByUserId(approval.getRequestedByUserId())
                .approvalStatus(approval.getApprovalStatus())
                .comments(approval.getComments())
                .requestReason(approval.getRequestReason())
                .ruleId(approval.getRuleId())
                .respondedAt(approval.getRespondedAtEpoch() != null
                        ? Instant.ofEpochMilli(approval.getRespondedAtEpoch()).toString() : null)
                .createdAt(approval.getCreatedAt() != null ? approval.getCreatedAt().toString() : null)
                .build();
    }
}
