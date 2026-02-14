package com.platform.model.dto.analytics;

import com.platform.model.dto.meta.FilterConfig;
import com.platform.model.dto.meta.SortConfig;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReportRequest {
    @NotBlank
    private String name;
    private String description;
    @NotNull
    private Long entityDefinitionId;
    @NotBlank
    private String reportType; // AGGREGATE or TABULAR
    private List<String> columns;
    private FilterConfig filter;
    private List<String> groupByFields;
    private List<SortConfig> sort;
    private String metricFunction; // COUNT, SUM, AVG, MAX, MIN
    private String metricField;
    private Boolean isPublic;
}
