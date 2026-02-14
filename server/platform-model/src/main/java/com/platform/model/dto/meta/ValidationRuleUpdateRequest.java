package com.platform.model.dto.meta;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ValidationRuleUpdateRequest {

    @Size(max = 100, message = "Name must not exceed 100 characters")
    private String name;

    @Size(max = 200)
    private String label;

    private String ruleType;

    @Size(max = 500)
    private String expression;

    @Size(max = 500)
    private String errorMessage;

    @Size(max = 100)
    private String fieldName;

    @Size(max = 500)
    private String condition;

    @Size(max = 500)
    private String description;

    @Size(max = 50)
    private String severity;

    private Long entityDefinitionId;
    private Long fieldDefinitionId;
    private Long sortOrder;
    private Boolean isActive;
}
