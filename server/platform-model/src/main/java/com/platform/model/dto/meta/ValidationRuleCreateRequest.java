package com.platform.model.dto.meta;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ValidationRuleCreateRequest {

    @NotBlank(message = "Name is required")
    @Size(max = 100, message = "Name must not exceed 100 characters")
    private String name;

    @Size(max = 200)
    private String label;

    @NotBlank(message = "Rule type is required")
    private String ruleType;

    @Size(max = 500)
    private String expression;

    @NotBlank(message = "Error message is required")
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

    @NotNull(message = "Entity definition ID is required")
    private Long entityDefinitionId;

    private Long fieldDefinitionId;
    private Long sortOrder;
    private Boolean isActive;
}
