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
public class ViewResponse {
    private Long id;
    private String name;
    private String description;
    private String viewType;
    private Long entityDefinitionId;
    private Long ownerUserId;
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
    private String status;
    private String createdAt;
    private String updatedAt;
    private Long createdBy;
    private Long updatedBy;
    private Integer version;
}
