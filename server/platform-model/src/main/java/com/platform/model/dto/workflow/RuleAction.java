package com.platform.model.dto.workflow;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RuleAction {
    private String type;
    private String field;
    private Object value;
    private Long targetEntityId;
    private Long targetRecordId;
    private Map<String, Object> fields;
    private String template;
    private String to;
    private Long assignToUserId;
    private String newStatus;
    private Long approverUserId;
    private String approvalReason;
    private String webhookUrl;
    private Map<String, String> webhookHeaders;
    private List<ApprovalStep> approvalChain;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ApprovalStep {
        private Long approverUserId;
        private String label;
    }
}
