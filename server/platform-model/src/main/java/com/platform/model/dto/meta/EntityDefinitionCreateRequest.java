package com.platform.model.dto.meta;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EntityDefinitionCreateRequest {

    @NotBlank(message = "Name is required")
    @Size(max = 100, message = "Name must not exceed 100 characters")
    @Pattern(regexp = "^[a-zA-Z][a-zA-Z0-9_]*$", message = "Name must start with a letter and contain only alphanumeric characters and underscores")
    private String name;

    @NotBlank(message = "Label is required")
    @Size(max = 200, message = "Label must not exceed 200 characters")
    private String label;

    @Size(max = 200)
    private String pluralLabel;

    @Size(max = 500)
    private String description;

    @Size(max = 100)
    private String icon;

    @Size(max = 100)
    private String module;

    @Size(max = 50)
    private String color;

    private Long sortOrder;
    private Boolean isSystem;
    private Boolean isAuditable;
    private Boolean isSearchable;
    private Long maxRecords;
}
