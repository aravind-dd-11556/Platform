package com.platform.model.dto.workflow;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApprovalChainRequest {
    @NotNull
    private Long entityId;
    @NotNull
    private Long recordId;
    private String reason;
    @NotEmpty
    private List<ApprovalStepDef> steps;
    private EscalationConfig escalation;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ApprovalStepDef {
        @NotNull
        private Long approverUserId;
        private String label;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EscalationConfig {
        private int timeoutMinutes;
        private Long escalateToUserId;
    }
}
