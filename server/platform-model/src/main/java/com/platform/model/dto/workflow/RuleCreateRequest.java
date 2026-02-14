package com.platform.model.dto.workflow;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class RuleCreateRequest {
    @NotBlank
    private String name;
    private String description;
    @NotNull
    private Long entityDefinitionId;
    @NotBlank
    private String triggerType;
    private String fieldChangedName;
    private String cronExpression;
    private String conditionLogic;
    private String errorHandling;
    private List<RuleCondition> conditions;
    @NotEmpty
    private List<RuleAction> actions;
    private Boolean active;
    private Long maxExecutionsPerHour;
}
