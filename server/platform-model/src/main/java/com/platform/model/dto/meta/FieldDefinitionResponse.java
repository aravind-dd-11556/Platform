package com.platform.model.dto.meta;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FieldDefinitionResponse {
    private Long id;
    private String name;
    private String label;
    private String fieldType;
    private String description;
    private String defaultValue;
    private String picklistValues;
    private String formulaExpression;
    private String lookupEntityName;
    private String lookupFieldName;
    private String validationRegex;
    private String helpText;
    private String placeholder;
    private Long maxLength;
    private Long entityDefinitionId;
    private Long sortOrder;
    private Boolean required;
    private Boolean unique;
    private Boolean isSearchable;
    private Boolean isSystem;
    private Long minValue;
    private Long maxValue;
    private Long decimalPlaces;
    private String columnName;
    // Phase 5: Relationship & Advanced Field metadata
    private Long lookupEntityId;
    private String rollupFunction;
    private String rollupFieldName;
    private Long rollupRelationshipId;
    private String mirrorFieldName;
    private Long mirrorRelationshipId;
    // AUTO_NUMBER configuration
    private String autoNumberPrefix;
    private String autoNumberFormat;
    private Long autoNumberStartValue;
    private String status;
    private String createdAt;
    private String updatedAt;
    private Long createdBy;
    private Long updatedBy;
    private Integer version;
}
