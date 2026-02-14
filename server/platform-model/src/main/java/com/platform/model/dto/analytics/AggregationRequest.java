package com.platform.model.dto.analytics;

import com.platform.model.dto.meta.FilterConfig;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AggregationRequest {
    @NotNull
    private Long entityId;
    @NotNull
    private String metric; // COUNT, SUM, AVG, MAX, MIN
    private String metricField; // domain field name (null for COUNT(*))
    private String groupByField; // domain field to group by
    private FilterConfig filter;
    @Builder.Default
    private Integer limit = 50;
    private String timeGrouping; // DAY, WEEK, MONTH, QUARTER, YEAR (for time-series)
    private String timeField; // domain field for time grouping (defaults to createdAt)
}
