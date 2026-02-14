package com.platform.service.oql;

import com.platform.model.dto.analytics.AggregationRequest;
import com.platform.model.dto.analytics.AggregationResponse;
import com.platform.model.dto.analytics.AggregationResult;
import com.platform.model.dto.oql.OqlExplainResult;
import com.platform.model.dto.oql.OqlQueryResponse;
import com.platform.model.dto.oql.OqlValidationResult;
import com.platform.service.analytics.AggregationService;
import com.platform.service.data.RecordService;
import com.platform.common.exception.PlatformException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class OqlExecutor {

    private final OqlTranslator translator;
    private final RecordService recordService;
    private final AggregationService aggregationService;
    private final OqlJoinExecutor joinExecutor;

    private static final int SUBQUERY_MAX_RESULTS = 1000;

    public OqlQueryResponse execute(String query) {
        OqlAst.SelectStatement ast = parseQuery(query);

        try {
            // Resolve any IN (SELECT ...) subqueries before translation
            ast = resolveSubqueries(ast);

            // JOIN queries use dedicated executor with native SQL
            if (ast.hasJoins()) {
                return joinExecutor.execute(ast);
            }

            OqlTranslator.OqlResult result = translator.translate(ast);

            if (result.aggregation()) {
                return executeAggregation(result);
            }

            Page<Map<String, Object>> page;
            if (result.filterConfig() != null && result.filterConfig().getConditions() != null
                    && !result.filterConfig().getConditions().isEmpty()) {
                page = recordService.findAllWithFilter(
                        result.entityId(), result.page(), result.size(),
                        result.sortBy(), result.sortDir(), result.filterConfig());
            } else {
                page = recordService.findAll(
                        result.entityId(), result.page(), result.size(),
                        result.sortBy(), result.sortDir(), null);
            }

            List<Map<String, Object>> data = page.getContent();

            // Filter to selected fields if not *
            if (result.selectedFields() != null && !result.selectedFields().contains("*")) {
                Set<String> selected = Set.copyOf(result.selectedFields());
                // Always include system fields
                Set<String> keepFields = new java.util.HashSet<>(selected);
                keepFields.addAll(Set.of("id", "createdAt", "updatedAt", "status"));

                data = data.stream().map(record -> {
                    Map<String, Object> filtered = new LinkedHashMap<>();
                    record.forEach((k, v) -> {
                        if (keepFields.contains(k)) filtered.put(k, v);
                    });
                    return filtered;
                }).toList();
            }

            return OqlQueryResponse.builder()
                    .data(data)
                    .entityId(result.entityId())
                    .entityName(result.entityName())
                    .page(page.getNumber())
                    .pageSize(page.getSize())
                    .total(page.getTotalElements())
                    .hasMore(page.hasNext())
                    .build();
        } catch (PlatformException e) {
            throw e; // Already proper exception — rethrow as-is
        } catch (Exception e) {
            log.error("OQL execution failed for query [{}]: {}", query, e.getMessage(), e);
            throw new PlatformException("OQL execution error: " + e.getMessage(),
                    HttpStatus.BAD_REQUEST, "OQL_EXECUTION_ERROR");
        }
    }

    private OqlQueryResponse executeAggregation(OqlTranslator.OqlResult result) {
        String groupByField = (result.groupByFields() != null && !result.groupByFields().isEmpty())
                ? result.groupByFields().get(0) : null;

        List<OqlAst.SelectField> aggFields = result.selectFields().stream()
                .filter(OqlAst.SelectField::isAggregate)
                .toList();

        // Identify distinct non-COUNT aggregates (each needs a separate AggregationService call)
        List<OqlAst.AggregateExpression> nonCountAggs = aggFields.stream()
                .map(OqlAst.SelectField::aggregate)
                .filter(a -> !"COUNT".equals(a.function()))
                .distinct()
                .toList();

        // Merged results keyed by groupValue (or "__single__" if no GROUP BY)
        Map<String, Map<String, Object>> mergedByGroup = new LinkedHashMap<>();

        if (nonCountAggs.isEmpty()) {
            // Only COUNT(*) — single call
            AggregationRequest request = AggregationRequest.builder()
                    .entityId(result.entityId())
                    .metric("COUNT")
                    .groupByField(groupByField)
                    .filter(result.filterConfig())
                    .limit(result.size())
                    .build();
            AggregationResponse resp = aggregationService.aggregate(request);
            for (AggregationResult r : resp.getResults()) {
                String key = groupByField != null ? r.getGroupValue() : "__single__";
                Map<String, Object> row = mergedByGroup.computeIfAbsent(key, k -> new LinkedHashMap<>());
                if (groupByField != null) row.put(groupByField, r.getGroupValue());
                row.put("COUNT(*)", r.getCount());
            }
        } else {
            // Execute each non-COUNT aggregate separately; AggregationService always returns count too
            for (OqlAst.AggregateExpression agg : nonCountAggs) {
                AggregationRequest request = AggregationRequest.builder()
                        .entityId(result.entityId())
                        .metric(agg.function())
                        .metricField("*".equals(agg.field()) ? null : agg.field())
                        .groupByField(groupByField)
                        .filter(result.filterConfig())
                        .limit(result.size())
                        .build();
                AggregationResponse resp = aggregationService.aggregate(request);
                String colName = agg.function() + "(" + agg.field() + ")";
                for (AggregationResult r : resp.getResults()) {
                    String key = groupByField != null ? r.getGroupValue() : "__single__";
                    Map<String, Object> row = mergedByGroup.computeIfAbsent(key, k -> new LinkedHashMap<>());
                    if (groupByField != null) row.putIfAbsent(groupByField, r.getGroupValue());
                    row.put(colName, r.getValue());
                    row.putIfAbsent("COUNT(*)", r.getCount());
                }
            }
        }

        // Include plain (non-aggregate) select fields in output keys
        // (they should match the GROUP BY fields, already present)

        List<Map<String, Object>> data = new ArrayList<>(mergedByGroup.values());

        return OqlQueryResponse.builder()
                .data(data)
                .entityId(result.entityId())
                .entityName(result.entityName())
                .aggregation(true)
                .total(data.size())
                .build();
    }

    public OqlValidationResult validate(String query) {
        try {
            parseQuery(query);
            return OqlValidationResult.builder().valid(true).errors(List.of()).build();
        } catch (OqlParseException e) {
            return OqlValidationResult.builder().valid(false).errors(List.of(e.getMessage())).build();
        }
    }

    public OqlExplainResult explain(String query) {
        OqlAst.SelectStatement ast = parseQuery(query);
        try {
            OqlTranslator.OqlResult result = translator.translate(ast);

            return OqlExplainResult.builder()
                    .entityId(result.entityId())
                    .entityName(result.entityName())
                    .resolvedFilter(result.filterConfig())
                    .sortBy(result.sortBy())
                    .sortDir(result.sortDir())
                    .selectedFields(result.selectedFields())
                    .page(result.page())
                    .size(result.size())
                    .aggregation(result.aggregation())
                    .groupByFields(result.groupByFields())
                    .build();
        } catch (PlatformException e) {
            throw e;
        } catch (Exception e) {
            log.error("OQL explain failed for query [{}]: {}", query, e.getMessage(), e);
            throw new PlatformException("OQL explain error: " + e.getMessage(),
                    HttpStatus.BAD_REQUEST, "OQL_EXECUTION_ERROR");
        }
    }

    private OqlAst.SelectStatement resolveSubqueries(OqlAst.SelectStatement ast) {
        if (ast.where() == null || ast.where().conditions().isEmpty()) {
            return ast;
        }

        List<OqlAst.Condition> resolvedConditions = new ArrayList<>();
        boolean hasSubquery = false;

        for (OqlAst.Condition cond : ast.where().conditions()) {
            if (cond.subquery() != null) {
                hasSubquery = true;
                List<String> values = executeSubquery(cond.subquery());
                // Replace subquery with resolved IN values
                resolvedConditions.add(new OqlAst.Condition(
                        cond.field(), "IN", null, null, values, cond.negated()));
            } else {
                resolvedConditions.add(cond);
            }
        }

        if (!hasSubquery) return ast;

        OqlAst.WhereClause resolvedWhere = new OqlAst.WhereClause(
                resolvedConditions, ast.where().logicOperators());

        return new OqlAst.SelectStatement(
                ast.fields(), ast.entityName(), resolvedWhere, ast.orderBy(),
                ast.limit(), ast.offset(), ast.selectFields(), ast.groupByFields());
    }

    private List<String> executeSubquery(OqlAst.SelectStatement subquery) {
        OqlTranslator.OqlResult result = translator.translate(subquery);

        // Cap subquery at SUBQUERY_MAX_RESULTS
        int size = Math.min(result.size(), SUBQUERY_MAX_RESULTS);

        Page<Map<String, Object>> page;
        if (result.filterConfig() != null && result.filterConfig().getConditions() != null
                && !result.filterConfig().getConditions().isEmpty()) {
            page = recordService.findAllWithFilter(
                    result.entityId(), 0, size,
                    result.sortBy(), result.sortDir(), result.filterConfig());
        } else {
            page = recordService.findAll(
                    result.entityId(), 0, size,
                    result.sortBy(), result.sortDir(), null);
        }

        // Extract first selected field values (typically "id")
        String targetField = (result.selectedFields() != null
                && !result.selectedFields().isEmpty()
                && !result.selectedFields().contains("*"))
                ? result.selectedFields().get(0) : "id";

        return page.getContent().stream()
                .map(r -> r.get(targetField))
                .filter(Objects::nonNull)
                .map(Object::toString)
                .toList();
    }

    private OqlAst.SelectStatement parseQuery(String query) {
        if (query == null || query.isBlank()) {
            throw new OqlParseException("Query cannot be empty");
        }
        OqlLexer lexer = new OqlLexer(query.trim());
        List<OqlToken> tokens = lexer.tokenize();
        OqlParser parser = new OqlParser(tokens);
        return parser.parse();
    }
}
