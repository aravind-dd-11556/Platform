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
public class RelationshipUpdateRequest {

    @Size(max = 100, message = "Name must not exceed 100 characters")
    private String name;

    @Size(max = 200)
    private String label;

    private String relationshipType;

    @Size(max = 100)
    private String sourceEntityName;

    @Size(max = 100)
    private String targetEntityName;

    @Size(max = 100)
    private String foreignKeyField;

    @Size(max = 100)
    private String junctionTableName;

    @Size(max = 100)
    private String cascadeType;

    @Size(max = 500)
    private String description;

    @Size(max = 100)
    private String inverseRelationName;

    private Long sourceEntityId;
    private Long targetEntityId;
    private Long sortOrder;
    private Boolean isRequired;
}
