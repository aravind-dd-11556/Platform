package com.platform.service.workflow;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.platform.common.context.TenantContext;
import com.platform.common.exception.EntityNotFoundException;
import com.platform.common.exception.PlatformException;
import com.platform.model.dto.workflow.ApprovalChainRequest;
import com.platform.model.dto.workflow.ApprovalChainResponse;
import com.platform.model.entity.DataApproval;
import com.platform.repository.workflow.DataApprovalRepository;
import com.platform.security.SecurityUtils;
import com.platform.service.notification.InAppNotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class ApprovalChainService {

    private final DataApprovalRepository approvalRepository;
    private final ObjectMapper objectMapper;
    private final InAppNotificationService notificationService;

    /**
     * Create a multi-step approval chain.
     */
    public ApprovalChainResponse createChain(ApprovalChainRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long userId = SecurityUtils.getCurrentUserId();

        // Build chain JSON
        List<Map<String, Object>> chain = new ArrayList<>();
        int stepNum = 1;
        for (ApprovalChainRequest.ApprovalStepDef step : request.getSteps()) {
            Map<String, Object> stepMap = new LinkedHashMap<>();
            stepMap.put("step", stepNum);
            stepMap.put("approverUserId", step.getApproverUserId());
            stepMap.put("label", step.getLabel());
            stepMap.put("status", "PENDING");
            chain.add(stepMap);
            stepNum++;
        }

        DataApproval approval = new DataApproval();
        approval.setTenantId(tenantId);
        approval.setEntityId(request.getEntityId());
        approval.setRecordId(request.getRecordId());
        approval.setRequestReason(request.getReason());
        approval.setRequestedByUserId(userId);
        approval.setApprovalStatus("PENDING");
        approval.setChainJson(serializeJson(chain));
        approval.setCurrentStep("1");
        approval.setChainStatus("IN_PROGRESS");

        // Set the first step's approver as the current approver
        approval.setApproverUserId(request.getSteps().get(0).getApproverUserId());

        if (request.getEscalation() != null) {
            approval.setEscalationConfigJson(serializeJson(request.getEscalation()));
        }

        approval = approvalRepository.save(approval);
        log.info("Created approval chain: id={}, steps={}, entity={}, record={}",
                approval.getId(), request.getSteps().size(), request.getEntityId(), request.getRecordId());

        // Notify first approver
        notificationService.send(tenantId, request.getSteps().get(0).getApproverUserId(),
                "Approval Request",
                "You have a new approval request: " + (request.getReason() != null ? request.getReason() : "No reason specified"),
                "APPROVAL", "APPROVAL", null);

        return toResponse(approval);
    }

    /**
     * Approve the current step and advance the chain.
     */
    public ApprovalChainResponse approve(Long approvalId, String comments) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long userId = SecurityUtils.getCurrentUserId();

        DataApproval approval = findApproval(approvalId, tenantId);
        validateCurrentApprover(approval, userId);

        List<Map<String, Object>> chain = deserializeChain(approval.getChainJson());
        int currentStep = Integer.parseInt(approval.getCurrentStep());

        // Mark current step as APPROVED
        Map<String, Object> step = chain.get(currentStep - 1);
        step.put("status", "APPROVED");
        step.put("comments", comments);
        step.put("respondedAt", Instant.now().toString());

        approval.setChainJson(serializeJson(chain));
        approval.setComments(comments);
        approval.setRespondedAtEpoch(Instant.now().toEpochMilli());

        if (currentStep < chain.size()) {
            // Advance to next step
            int nextStep = currentStep + 1;
            approval.setCurrentStep(String.valueOf(nextStep));
            Map<String, Object> nextStepMap = chain.get(nextStep - 1);
            Long nextApprover = ((Number) nextStepMap.get("approverUserId")).longValue();
            approval.setApproverUserId(nextApprover);
            approval.setApprovalStatus("PENDING");

            // Notify next approver
            notificationService.send(tenantId, nextApprover,
                    "Approval Request - Step " + nextStep,
                    "Previous step approved. Your approval is now needed.",
                    "APPROVAL", "APPROVAL", null);

            log.info("Approval chain {} advanced to step {}", approvalId, nextStep);
        } else {
            // All steps complete
            approval.setChainStatus("APPROVED");
            approval.setApprovalStatus("APPROVED");

            // Notify requester
            if (approval.getRequestedByUserId() != null) {
                notificationService.send(tenantId, approval.getRequestedByUserId(),
                        "Approval Complete",
                        "Your approval request has been fully approved.",
                        "SUCCESS", "APPROVAL", null);
            }
            log.info("Approval chain {} fully approved", approvalId);
        }

        approval = approvalRepository.save(approval);
        return toResponse(approval);
    }

    /**
     * Reject the current step, ending the chain.
     */
    public ApprovalChainResponse reject(Long approvalId, String comments) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long userId = SecurityUtils.getCurrentUserId();

        DataApproval approval = findApproval(approvalId, tenantId);
        validateCurrentApprover(approval, userId);

        List<Map<String, Object>> chain = deserializeChain(approval.getChainJson());
        int currentStep = Integer.parseInt(approval.getCurrentStep());

        // Mark current step as REJECTED
        Map<String, Object> step = chain.get(currentStep - 1);
        step.put("status", "REJECTED");
        step.put("comments", comments);
        step.put("respondedAt", Instant.now().toString());

        approval.setChainJson(serializeJson(chain));
        approval.setComments(comments);
        approval.setRespondedAtEpoch(Instant.now().toEpochMilli());
        approval.setChainStatus("REJECTED");
        approval.setApprovalStatus("REJECTED");

        approval = approvalRepository.save(approval);

        // Notify requester
        if (approval.getRequestedByUserId() != null) {
            notificationService.send(tenantId, approval.getRequestedByUserId(),
                    "Approval Rejected",
                    "Your approval request was rejected at step " + currentStep + ". " +
                            (comments != null ? "Reason: " + comments : ""),
                    "ERROR", "APPROVAL", null);
        }

        log.info("Approval chain {} rejected at step {}", approvalId, currentStep);
        return toResponse(approval);
    }

    /**
     * Get chain detail.
     */
    @Transactional(readOnly = true)
    public ApprovalChainResponse getChain(Long approvalId) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        DataApproval approval = findApproval(approvalId, tenantId);
        return toResponse(approval);
    }

    /**
     * Get pending approvals for the current user.
     */
    @Transactional(readOnly = true)
    public List<ApprovalChainResponse> getPendingApprovals() {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long userId = SecurityUtils.getCurrentUserId();
        List<DataApproval> approvals = approvalRepository
                .findByTenantIdAndBigint03AndText01AndStatusNot(tenantId, userId, "PENDING", "DELETED");
        return approvals.stream().map(this::toResponse).toList();
    }

    /**
     * Get approvals requested by the current user.
     */
    @Transactional(readOnly = true)
    public List<ApprovalChainResponse> getMyRequests() {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long userId = SecurityUtils.getCurrentUserId();
        List<DataApproval> approvals = approvalRepository
                .findByTenantIdAndBigint04AndStatusNot(tenantId, userId, "DELETED");
        return approvals.stream().map(this::toResponse).toList();
    }

    private DataApproval findApproval(Long id, Long tenantId) {
        return approvalRepository.findById(id)
                .filter(a -> a.getTenantId().equals(tenantId) && !"DELETED".equals(a.getStatus()))
                .orElseThrow(() -> new EntityNotFoundException("Approval", id));
    }

    private void validateCurrentApprover(DataApproval approval, Long userId) {
        if (!approval.getApproverUserId().equals(userId) && !SecurityUtils.hasRole("ADMIN")) {
            throw new PlatformException("You are not the current approver for this request");
        }
        if (!"PENDING".equals(approval.getApprovalStatus())) {
            throw new PlatformException("This approval step has already been processed");
        }
    }

    private ApprovalChainResponse toResponse(DataApproval a) {
        List<ApprovalChainResponse.StepInfo> steps = new ArrayList<>();
        if (a.getChainJson() != null) {
            List<Map<String, Object>> chain = deserializeChain(a.getChainJson());
            for (Map<String, Object> s : chain) {
                steps.add(ApprovalChainResponse.StepInfo.builder()
                        .step(((Number) s.get("step")).intValue())
                        .approverUserId(((Number) s.get("approverUserId")).longValue())
                        .label((String) s.get("label"))
                        .status((String) s.get("status"))
                        .comments((String) s.get("comments"))
                        .respondedAt((String) s.get("respondedAt"))
                        .build());
            }
        }

        int currentStep = 1;
        try {
            if (a.getCurrentStep() != null) currentStep = Integer.parseInt(a.getCurrentStep());
        } catch (NumberFormatException ignored) {}

        return ApprovalChainResponse.builder()
                .id(a.getId())
                .entityId(a.getEntityId())
                .recordId(a.getRecordId())
                .reason(a.getRequestReason())
                .currentStep(currentStep)
                .chainStatus(a.getChainStatus())
                .approvalStatus(a.getApprovalStatus())
                .steps(steps)
                .requestedByUserId(a.getRequestedByUserId())
                .createdAt(a.getCreatedAt() != null ? a.getCreatedAt().toString() : null)
                .build();
    }

    private String serializeJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            throw new PlatformException("Failed to serialize JSON: " + e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> deserializeChain(String json) {
        if (json == null || json.isBlank()) return new ArrayList<>();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            log.error("Failed to deserialize chain JSON: {}", e.getMessage());
            return new ArrayList<>();
        }
    }
}
