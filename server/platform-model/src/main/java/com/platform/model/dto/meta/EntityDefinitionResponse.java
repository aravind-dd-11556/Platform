package com.platform.model.dto.meta;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EntityDefinitionResponse {
    private Long id;
    private String name;
    private String label;
    private String pluralLabel;
    private String description;
    private String icon;
    private String module;
    private String tableName;
    private String apiPath;
    private String color;
    private String nameFieldId;
    private Long sortOrder;
    private Boolean isSystem;
    private Boolean isAuditable;
    private Boolean isSearchable;
    private Long maxRecords;
    private String status;
    private String createdAt;
    private String updatedAt;
    private Long createdBy;
    private Long updatedBy;
    private Integer version;
}
