package com.platform.model.dto.workflow;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ApprovalResponse {
    private Long id;
    private Long entityId;
    private Long recordId;
    private Long approverUserId;
    private Long requestedByUserId;
    private String approvalStatus;
    private String comments;
    private String requestReason;
    private Long ruleId;
    private String respondedAt;
    private String createdAt;
}
