package com.platform.model.dto.analytics;

import com.platform.model.dto.meta.FilterConfig;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WidgetConfig {
    private String id; // UUID
    private String title;
    private String type; // CHART, KPI, TABLE
    private Long entityId;
    private String chartType; // BAR, LINE, PIE
    private String metric; // COUNT, SUM, AVG, MAX, MIN
    private String metricField;
    private String groupByField;
    private FilterConfig filter;
    @Builder.Default
    private Integer width = 6; // grid units (out of 12)
    @Builder.Default
    private Integer height = 300; // pixels
}
