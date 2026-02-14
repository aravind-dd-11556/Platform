package com.platform.model.dto.analytics;

import com.platform.model.dto.meta.FilterConfig;
import com.platform.model.dto.meta.SortConfig;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReportResponse {
    private Long id;
    private String name;
    private String description;
    private Long entityDefinitionId;
    private String reportType;
    private List<String> columns;
    private FilterConfig filter;
    private List<String> groupByFields;
    private List<SortConfig> sort;
    private String metricFunction;
    private String metricField;
    private Boolean isPublic;
    private Long ownerUserId;
    private String createdAt;
    private String updatedAt;
    private String status;
}
