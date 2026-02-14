package com.platform.model.dto.meta;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FieldDefinitionCreateRequest {

    @NotBlank(message = "Name is required")
    @Size(max = 100, message = "Name must not exceed 100 characters")
    private String name;

    @NotBlank(message = "Label is required")
    @Size(max = 200, message = "Label must not exceed 200 characters")
    private String label;

    @NotBlank(message = "Field type is required")
    private String fieldType;

    @Size(max = 500)
    private String description;

    @Size(max = 500)
    private String defaultValue;

    @Size(max = 500)
    private String picklistValues;

    @Size(max = 500)
    private String formulaExpression;

    @Size(max = 100)
    private String lookupEntityName;

    @Size(max = 100)
    private String lookupFieldName;

    @Size(max = 500)
    private String validationRegex;

    @Size(max = 500)
    private String helpText;

    @Size(max = 200)
    private String placeholder;

    private Long maxLength;
    private Long sortOrder;
    private Boolean required;
    private Boolean unique;
    private Boolean isSearchable;
    private Boolean isSystem;
    private Long minValue;
    private Long maxValue;
    private Long decimalPlaces;

    // Phase 5: Relationship & Advanced Field metadata
    private Long lookupEntityId;

    @Size(max = 50)
    private String rollupFunction;

    @Size(max = 100)
    private String rollupFieldName;

    private Long rollupRelationshipId;

    @Size(max = 100)
    private String mirrorFieldName;

    private Long mirrorRelationshipId;

    // AUTO_NUMBER configuration
    @Size(max = 50)
    private String autoNumberPrefix;

    @Size(max = 50)
    private String autoNumberFormat;

    private Long autoNumberStartValue;
}
