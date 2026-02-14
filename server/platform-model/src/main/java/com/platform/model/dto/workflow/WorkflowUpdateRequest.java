package com.platform.model.dto.workflow;

import lombok.Data;

import java.util.List;

@Data
public class WorkflowUpdateRequest {
    private String name;
    private String description;
    private String triggerType;
    private String fieldChangedName;
    private String cronExpression;
    private String conditionLogic;
    private List<RuleCondition> conditions;
    private String stepsJson;
    private Long timeoutMinutes;
}
