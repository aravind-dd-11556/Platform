package com.platform.model.dto.workflow;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class RuleResponse {
    private Long id;
    private String name;
    private String description;
    private Long entityDefinitionId;
    private String triggerType;
    private String fieldChangedName;
    private String cronExpression;
    private String conditionLogic;
    private String errorHandling;
    private List<RuleCondition> conditions;
    private List<RuleAction> actions;
    private boolean active;
    private Long executionCount;
    private String lastExecutionTime;
    private Long maxExecutionsPerHour;
    private Long workflowId;
    private Long sortOrder;
    private String status;
    private String createdAt;
    private String updatedAt;
    private Long createdBy;
}
