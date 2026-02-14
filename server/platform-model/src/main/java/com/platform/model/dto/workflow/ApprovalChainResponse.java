package com.platform.model.dto.workflow;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApprovalChainResponse {
    private Long id;
    private Long entityId;
    private Long recordId;
    private String reason;
    private int currentStep;
    private String chainStatus;
    private String approvalStatus;
    private List<StepInfo> steps;
    private Long requestedByUserId;
    private String createdAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StepInfo {
        private int step;
        private Long approverUserId;
        private String label;
        private String status; // PENDING, APPROVED, REJECTED, SKIPPED
        private String comments;
        private String respondedAt;
    }
}
