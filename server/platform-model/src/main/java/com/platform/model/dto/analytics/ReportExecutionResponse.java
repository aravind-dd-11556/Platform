package com.platform.model.dto.analytics;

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
public class ReportExecutionResponse {
    private String reportType; // AGGREGATE or TABULAR
    private AggregationResponse aggregation; // for AGGREGATE reports
    private List<Map<String, Object>> data; // for TABULAR reports
    private Integer page;
    private Integer pageSize;
    private Long total;
    private Boolean hasMore;
}
