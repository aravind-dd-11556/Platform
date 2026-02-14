package com.platform.service.analytics;

import com.platform.model.dto.analytics.AggregationRequest;
import com.platform.model.dto.analytics.AggregationResponse;
import com.platform.model.dto.analytics.WidgetConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
@Slf4j
public class DashboardDataService {

    private final AggregationService aggregationService;

    public Map<String, Object> executeWidget(WidgetConfig widget) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("widgetId", widget.getId());
        result.put("title", widget.getTitle());
        result.put("type", widget.getType());

        try {
            if ("KPI".equalsIgnoreCase(widget.getType())) {
                result.putAll(executeKpiWidget(widget));
            } else if ("CHART".equalsIgnoreCase(widget.getType())) {
                result.putAll(executeChartWidget(widget));
            } else if ("TABLE".equalsIgnoreCase(widget.getType())) {
                result.putAll(executeChartWidget(widget)); // TABLE uses same aggregation
            }
        } catch (Exception e) {
            log.warn("Widget execution failed: widgetId={}, error={}", widget.getId(), e.getMessage());
            result.put("error", e.getMessage());
        }

        return result;
    }

    public List<Map<String, Object>> executeAllWidgets(List<WidgetConfig> widgets) {
        List<Map<String, Object>> results = new ArrayList<>();
        for (WidgetConfig widget : widgets) {
            results.add(executeWidget(widget));
        }
        return results;
    }

    private Map<String, Object> executeKpiWidget(WidgetConfig widget) {
        Map<String, Object> data = new LinkedHashMap<>();

        AggregationRequest req = AggregationRequest.builder()
                .entityId(widget.getEntityId())
                .metric(widget.getMetric() != null ? widget.getMetric() : "COUNT")
                .metricField(widget.getMetricField())
                .filter(widget.getFilter())
                .limit(1)
                .build();

        AggregationResponse response = aggregationService.aggregate(req);
        data.put("value", response.getTotal());
        data.put("label", widget.getTitle());

        return data;
    }

    private Map<String, Object> executeChartWidget(WidgetConfig widget) {
        Map<String, Object> data = new LinkedHashMap<>();

        AggregationRequest req = AggregationRequest.builder()
                .entityId(widget.getEntityId())
                .metric(widget.getMetric() != null ? widget.getMetric() : "COUNT")
                .metricField(widget.getMetricField())
                .groupByField(widget.getGroupByField())
                .filter(widget.getFilter())
                .limit(50)
                .build();

        AggregationResponse response = aggregationService.aggregate(req);

        List<String> labels = new ArrayList<>();
        List<Double> values = new ArrayList<>();

        response.getResults().forEach(r -> {
            labels.add(r.getGroupValue() != null ? r.getGroupValue() : "(empty)");
            values.add(r.getValue() != null ? r.getValue() : 0.0);
        });

        data.put("labels", labels);
        data.put("values", values);
        data.put("total", response.getTotal());

        return data;
    }
}
