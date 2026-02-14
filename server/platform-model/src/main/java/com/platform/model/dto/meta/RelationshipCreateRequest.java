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
public class RelationshipCreateRequest {

    @NotBlank(message = "Name is required")
    @Size(max = 100, message = "Name must not exceed 100 characters")
    private String name;

    @Size(max = 200)
    private String label;

    @NotBlank(message = "Relationship type is required")
    private String relationshipType;

    @NotBlank(message = "Source entity name is required")
    @Size(max = 100)
    private String sourceEntityName;

    @NotBlank(message = "Target entity name is required")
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

    @NotNull(message = "Source entity ID is required")
    private Long sourceEntityId;

    @NotNull(message = "Target entity ID is required")
    private Long targetEntityId;

    private Long sortOrder;
    private Boolean isRequired;
}
