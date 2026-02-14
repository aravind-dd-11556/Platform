package com.platform.model.dto.meta;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ValidationRuleResponse {
    private Long id;
    private String name;
    private String label;
    private String ruleType;
    private String expression;
    private String errorMessage;
    private String fieldName;
    private String condition;
    private String description;
    private String severity;
    private Long entityDefinitionId;
    private Long fieldDefinitionId;
    private Long sortOrder;
    private Boolean isActive;
    private String status;
    private String createdAt;
    private String updatedAt;
    private Long createdBy;
    private Long updatedBy;
    private Integer version;
}
