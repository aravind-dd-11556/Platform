package com.platform.model.dto.meta;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ViewCreateRequest {
    @NotBlank
    private String name;
    private String description;
    @NotBlank
    private String viewType;
    @NotNull
    private Long entityDefinitionId;
    private List<String> columns;
    private FilterConfig filter;
    private List<SortConfig> sort;
    private Boolean isDefault;
    private Boolean isPublic;
    private Long sortOrder;
    private Long rowsPerPage;
    private String color;
    private String icon;
    private Map<String, Object> config;
}
