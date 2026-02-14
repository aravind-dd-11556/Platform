package com.platform.model.dto.workflow;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class WorkflowResponse {
    private Long id;
    private String name;
    private String description;
    private Long entityDefinitionId;
    private String triggerType;
    private String fieldChangedName;
    private String cronExpression;
    private String conditionLogic;
    private List<RuleCondition> conditions;
    private String stepsJson;
    private boolean active;
    private Long executionCount;
    private Long timeoutMinutes;
    private String status;
    private String createdAt;
    private String updatedAt;
    private Long createdBy;
}
