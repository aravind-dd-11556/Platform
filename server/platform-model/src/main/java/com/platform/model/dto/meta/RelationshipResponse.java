package com.platform.model.dto.meta;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RelationshipResponse {
    private Long id;
    private String name;
    private String label;
    private String relationshipType;
    private String sourceEntityName;
    private String targetEntityName;
    private String foreignKeyField;
    private String junctionTableName;
    private String cascadeType;
    private String description;
    private String inverseRelationName;
    private Long sourceEntityId;
    private Long targetEntityId;
    private Long sortOrder;
    private Boolean isRequired;
    private String status;
    private String createdAt;
    private String updatedAt;
    private Long createdBy;
    private Long updatedBy;
    private Integer version;
}
