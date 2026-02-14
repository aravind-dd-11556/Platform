package com.platform.model.dto.workflow;

import lombok.Data;

import java.util.List;

@Data
public class RuleUpdateRequest {
    private String name;
    private String description;
    private String triggerType;
    private String fieldChangedName;
    private String cronExpression;
    private String conditionLogic;
    private String errorHandling;
    private List<RuleCondition> conditions;
    private List<RuleAction> actions;
    private Long maxExecutionsPerHour;
}
