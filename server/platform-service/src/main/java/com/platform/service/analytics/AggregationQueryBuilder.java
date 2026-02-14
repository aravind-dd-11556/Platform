package com.platform.service.analytics;

import com.platform.model.dto.meta.FilterCondition;
import com.platform.model.dto.meta.FilterConfig;
import com.platform.model.entity.MetaFieldDefinition;
import com.platform.model.enums.FilterOperator;
import com.platform.service.data.DynamicFieldMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
@RequiredArgsConstructor
public class AggregationQueryBuilder {

    private static final Pattern COLUMN_PATTERN = Pattern.compile("^(text|bigint)(\\d{2})$");
    private static final Set<String> TEXT_NUMERIC_TYPES = Set.of("DECIMAL", "PERCENT", "CURRENCY");
    private static final Set<String> VALID_METRICS = Set.of("COUNT", "SUM", "AVG", "MAX", "MIN");
    private static final Set<String> VALID_TIME_GROUPINGS = Set.of("DAY", "WEEK", "MONTH", "QUARTER", "YEAR");

    private final DynamicFieldMapper fieldMapper;

    public NativeQuerySpec build(Long entityId, Long tenantId, String metric,
                                  String metricPhysicalCol, String metricFieldType,
                                  String groupByPhysicalCol,
                                  FilterConfig filter, List<MetaFieldDefinition> fieldDefs,
                                  Set<Long> securityFilterIds, int limit) {
        return build(entityId, tenantId, metric, metricPhysicalCol, metricFieldType,
                groupByPhysicalCol, filter, fieldDefs, securityFilterIds, limit, null, null);
    }

    public NativeQuerySpec build(Long entityId, Long tenantId, String metric,
                                  String metricPhysicalCol, String metricFieldType,
                                  String groupByPhysicalCol,
                                  FilterConfig filter, List<MetaFieldDefinition> fieldDefs,
                                  Set<Long> securityFilterIds, int limit,
                                  String timeGrouping, String timeDbCol) {

        if (!VALID_METRICS.contains(metric.toUpperCase())) {
            throw new IllegalArgumentException("Invalid metric: " + metric);
        }

        boolean hasTimeSeries = timeGrouping != null && VALID_TIME_GROUPINGS.contains(timeGrouping.toUpperCase());
        String timeTruncExpr = null;
        if (hasTimeSeries) {
            String col = timeDbCol != null ? timeDbCol : "created_at";
            timeTruncExpr = "DATE_TRUNC('" + timeGrouping.toLowerCase() + "', " + col + ")";
        }

        StringBuilder sql = new StringBuilder("SELECT ");
        Map<String, Object> params = new LinkedHashMap<>();
        int paramIdx = 0;

        // SELECT clause
        String groupByDbCol = toDbColumn(groupByPhysicalCol);
        String metricDbCol = toDbColumn(metricPhysicalCol);

        if (hasTimeSeries) {
            sql.append(timeTruncExpr).append(" AS group_val, ");
        } else if (groupByDbCol != null) {
            sql.append(groupByDbCol).append(" AS group_val, ");
        }

        sql.append("COUNT(*) AS cnt");

        if (!"COUNT".equalsIgnoreCase(metric) && metricDbCol != null) {
            String metricExpr = buildMetricExpression(metricDbCol, metricFieldType);
            sql.append(", ").append(metric.toUpperCase()).append("(").append(metricExpr).append(") AS val");
        }

        // FROM clause
        sql.append(" FROM data_entity");

        // WHERE clause
        sql.append(" WHERE tenant_id = :p").append(paramIdx);
        params.put("p" + paramIdx, tenantId);
        paramIdx++;

        sql.append(" AND entity_id = :p").append(paramIdx);
        params.put("p" + paramIdx, entityId);
        paramIdx++;

        sql.append(" AND status <> 'DELETED'");

        // Security filter
        if (securityFilterIds != null && !securityFilterIds.isEmpty()) {
            sql.append(" AND id IN (:secIds)");
            params.put("secIds", securityFilterIds);
        }

        // User filter conditions
        if (filter != null && filter.getConditions() != null && !filter.getConditions().isEmpty()) {
            ParamCounter counter = new ParamCounter(paramIdx);
            String filterClause = buildFilterClause(filter, fieldDefs, params, counter);
            if (!filterClause.isEmpty()) {
                sql.append(" AND (").append(filterClause).append(")");
            }
            paramIdx = counter.value;
        }

        // GROUP BY
        if (hasTimeSeries) {
            sql.append(" GROUP BY ").append(timeTruncExpr);
            sql.append(" ORDER BY group_val ASC");
        } else if (groupByDbCol != null) {
            sql.append(" GROUP BY ").append(groupByDbCol);
            sql.append(" ORDER BY cnt DESC");
        }

        // LIMIT
        sql.append(" LIMIT :lim");
        params.put("lim", limit);

        return new NativeQuerySpec(sql.toString(), params);
    }

    private String buildFilterClause(FilterConfig filter, List<MetaFieldDefinition> fieldDefs,
                                      Map<String, Object> params, ParamCounter counter) {
        List<String> predicates = new ArrayList<>();
        String logic = "OR".equalsIgnoreCase(filter.getLogic()) ? " OR " : " AND ";

        for (FilterCondition condition : filter.getConditions()) {
            String physicalCol = fieldMapper.translateFilterField(condition.getField(), fieldDefs);
            if (physicalCol == null) continue;

            String dbCol = toDbColumn(physicalCol);
            if (dbCol == null) continue;

            FilterOperator op;
            try {
                op = FilterOperator.valueOf(condition.getOp());
            } catch (IllegalArgumentException e) {
                continue;
            }

            boolean isBigint = physicalCol.startsWith("bigint");
            String predicate = buildOperatorPredicate(dbCol, op, condition.getValue(), isBigint, params, counter);
            if (predicate != null) {
                predicates.add(predicate);
            }
        }

        return String.join(logic, predicates);
    }

    private String buildOperatorPredicate(String dbCol, FilterOperator op, String value,
                                           boolean isBigint, Map<String, Object> params, ParamCounter counter) {
        String paramName = "p" + counter.value++;

        return switch (op) {
            case EQUALS -> {
                params.put(paramName, isBigint ? Long.parseLong(value) : value);
                yield dbCol + " = :" + paramName;
            }
            case NOT_EQUALS -> {
                params.put(paramName, isBigint ? Long.parseLong(value) : value);
                yield dbCol + " <> :" + paramName;
            }
            case GREATER_THAN -> {
                params.put(paramName, Long.parseLong(value));
                yield dbCol + " > :" + paramName;
            }
            case GREATER_THAN_OR_EQUAL -> {
                params.put(paramName, Long.parseLong(value));
                yield dbCol + " >= :" + paramName;
            }
            case LESS_THAN -> {
                params.put(paramName, Long.parseLong(value));
                yield dbCol + " < :" + paramName;
            }
            case LESS_THAN_OR_EQUAL -> {
                params.put(paramName, Long.parseLong(value));
                yield dbCol + " <= :" + paramName;
            }
            case CONTAINS -> {
                params.put(paramName, "%" + value + "%");
                yield "LOWER(" + dbCol + ") LIKE LOWER(:" + paramName + ")";
            }
            case NOT_CONTAINS -> {
                params.put(paramName, "%" + value + "%");
                yield "LOWER(" + dbCol + ") NOT LIKE LOWER(:" + paramName + ")";
            }
            case STARTS_WITH -> {
                params.put(paramName, value + "%");
                yield "LOWER(" + dbCol + ") LIKE LOWER(:" + paramName + ")";
            }
            case ENDS_WITH -> {
                params.put(paramName, "%" + value);
                yield "LOWER(" + dbCol + ") LIKE LOWER(:" + paramName + ")";
            }
            case IS_NULL -> {
                counter.value--; // No param needed
                yield dbCol + " IS NULL";
            }
            case IS_NOT_NULL -> {
                counter.value--;
                yield dbCol + " IS NOT NULL";
            }
            case IN -> {
                List<String> values = List.of(value.split("\\|"));
                if (isBigint) {
                    params.put(paramName, values.stream().map(Long::parseLong).toList());
                } else {
                    params.put(paramName, values);
                }
                yield dbCol + " IN (:" + paramName + ")";
            }
        };
    }

    private String buildMetricExpression(String dbCol, String fieldType) {
        if (fieldType != null && TEXT_NUMERIC_TYPES.contains(fieldType.toUpperCase())) {
            return "CAST(" + dbCol + " AS NUMERIC)";
        }
        return dbCol;
    }

    static String toDbColumn(String jpaProperty) {
        if (jpaProperty == null) return null;
        Matcher m = COLUMN_PATTERN.matcher(jpaProperty);
        if (m.matches()) {
            return m.group(1) + "_" + m.group(2);
        }
        // System fields pass through
        if (Set.of("id", "created_at", "updated_at", "created_by", "status", "tenant_id", "entity_id")
                .contains(jpaProperty)) {
            return jpaProperty;
        }
        // Handle camelCase system fields
        return switch (jpaProperty) {
            case "createdAt" -> "created_at";
            case "updatedAt" -> "updated_at";
            case "createdBy" -> "created_by";
            case "updatedBy" -> "updated_by";
            case "tenantId" -> "tenant_id";
            case "entityId" -> "entity_id";
            default -> null;
        };
    }

    public record NativeQuerySpec(String sql, Map<String, Object> params) {}

    private static class ParamCounter {
        int value;
        ParamCounter(int initial) { this.value = initial; }
    }
}
