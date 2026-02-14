package com.platform.model.dto.meta;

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
public class ViewUpdateRequest {
    private String name;
    private String description;
    private String viewType;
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
