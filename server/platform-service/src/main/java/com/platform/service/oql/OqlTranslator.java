package com.platform.service.oql;

import com.platform.common.constants.StatusConstants;
import com.platform.common.context.TenantContext;
import com.platform.model.dto.meta.FilterCondition;
import com.platform.model.dto.meta.FilterConfig;
import com.platform.model.entity.MetaEntityDefinition;
import com.platform.repository.meta.MetaEntityDefinitionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class OqlTranslator {

    private final MetaEntityDefinitionRepository entityDefRepository;

    public OqlResult translate(OqlAst.SelectStatement ast) {
        Long tenantId = TenantContext.getTenantIdOrDefault();

        // Resolve entity name to ID
        MetaEntityDefinition entityDef = entityDefRepository
                .findByTenantIdAndText01AndStatusNot(tenantId, ast.entityName(), StatusConstants.DELETED)
                .orElseThrow(() -> new OqlParseException("Unknown entity: " + ast.entityName()));

        Long entityId = entityDef.getId();

        // Translate WHERE clause to FilterConfig
        FilterConfig filterConfig = translateWhere(ast.where());

        // Translate ORDER BY
        String sortBy = "id";
        String sortDir = "asc";
        if (ast.orderBy() != null && !ast.orderBy().isEmpty()) {
            OqlAst.OrderByClause first = ast.orderBy().get(0);
            sortBy = first.field();
            sortDir = first.direction().toLowerCase();
        }

        // Translate LIMIT/OFFSET to page/size
        int limit = ast.limit() != null ? ast.limit() : 20;
        int offset = ast.offset() != null ? ast.offset() : 0;
        int page = limit > 0 ? offset / limit : 0;

        // Selected fields
        List<String> selectedFields = ast.fields();

        // Aggregation detection
        boolean aggregation = ast.hasAggregation();

        return new OqlResult(entityId, ast.entityName(), filterConfig, sortBy, sortDir, page, limit,
                selectedFields, aggregation, ast.selectFields(), ast.groupByFields());
    }

    private FilterConfig translateWhere(OqlAst.WhereClause where) {
        if (where == null || where.conditions().isEmpty()) {
            return null;
        }

        List<FilterCondition> conditions = new ArrayList<>();
        for (OqlAst.Condition cond : where.conditions()) {
            conditions.add(translateCondition(cond));
        }

        // Determine logic: if all operators are the same, use that; otherwise default to AND
        String logic = "AND";
        if (where.logicOperators() != null && !where.logicOperators().isEmpty()) {
            boolean allOr = where.logicOperators().stream().allMatch("OR"::equals);
            if (allOr) logic = "OR";
        }

        return FilterConfig.builder().logic(logic).conditions(conditions).build();
    }

    private FilterCondition translateCondition(OqlAst.Condition cond) {
        String op = translateOperator(cond.operator());
        String value = cond.value();

        // Handle IN: join values with pipe separator (existing FilterOperator.IN uses pipe)
        if ("IN".equals(op) && cond.inValues() != null) {
            value = cond.inValues().stream().collect(Collectors.joining("|"));
        }

        // Handle negation by swapping operator
        if (cond.negated()) {
            op = negateOperator(op);
        }

        return FilterCondition.builder()
                .field(cond.field())
                .op(op)
                .value(value)
                .build();
    }

    private String translateOperator(String oqlOp) {
        return switch (oqlOp) {
            case "EQUALS" -> "EQUALS";
            case "NOT_EQUALS" -> "NOT_EQUALS";
            case "GREATER_THAN" -> "GREATER_THAN";
            case "LESS_THAN" -> "LESS_THAN";
            case "GREATER_THAN_OR_EQUAL" -> "GREATER_THAN_OR_EQUAL";
            case "LESS_THAN_OR_EQUAL" -> "LESS_THAN_OR_EQUAL";
            case "LIKE" -> "CONTAINS";
            case "IN" -> "IN";
            case "IS_NULL" -> "IS_NULL";
            case "IS_NOT_NULL" -> "IS_NOT_NULL";
            case "BETWEEN" -> "GREATER_THAN_OR_EQUAL"; // simplified: only uses first value
            default -> "EQUALS";
        };
    }

    private String negateOperator(String op) {
        return switch (op) {
            case "EQUALS" -> "NOT_EQUALS";
            case "NOT_EQUALS" -> "EQUALS";
            case "IS_NULL" -> "IS_NOT_NULL";
            case "IS_NOT_NULL" -> "IS_NULL";
            case "CONTAINS" -> "NOT_CONTAINS";
            case "NOT_CONTAINS" -> "CONTAINS";
            default -> op;
        };
    }

    public record OqlResult(
            Long entityId,
            String entityName,
            FilterConfig filterConfig,
            String sortBy,
            String sortDir,
            int page,
            int size,
            List<String> selectedFields,
            boolean aggregation,
            List<OqlAst.SelectField> selectFields,
            List<String> groupByFields
    ) {
        /** Backward-compatible constructor (no aggregation). */
        public OqlResult(Long entityId, String entityName, FilterConfig filterConfig,
                         String sortBy, String sortDir, int page, int size, List<String> selectedFields) {
            this(entityId, entityName, filterConfig, sortBy, sortDir, page, size,
                 selectedFields, false, null, null);
        }
    }
}
