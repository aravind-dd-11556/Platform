package com.platform.model.dto.workflow;

import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
@Builder
public class RuleExecutionResponse {
    private Long instanceId;
    private Long ruleId;
    private String ruleName;
    private Long entityId;
    private Long recordId;
    private String instanceStatus;
    private String errorMessage;
    private String startedAt;
    private String completedAt;
    private List<Map<String, Object>> executionLog;
}
