package com.platform.model.dto.analytics;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AggregationResponse {
    private Long entityId;
    private String entityName;
    private String metric;
    private String metricField;
    private String groupByField;
    private List<AggregationResult> results;
    private Double total;
}
