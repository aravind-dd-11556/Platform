package com.platform.service.oql;

import java.util.List;

public class OqlAst {

    /**
     * A select field can be either a plain field name or an aggregate expression.
     */
    public record SelectField(
            String fieldName,                   // plain field (e.g., "status") or null if aggregate
            AggregateExpression aggregate       // null if plain field
    ) {
        public boolean isAggregate() {
            return aggregate != null;
        }

        public static SelectField plain(String fieldName) {
            return new SelectField(fieldName, null);
        }

        public static SelectField agg(AggregateExpression aggregate) {
            return new SelectField(null, aggregate);
        }
    }

    public record AggregateExpression(
            String function,    // COUNT, SUM, AVG, MAX, MIN
            String field        // field name inside function, or "*" for COUNT(*)
    ) {}

    public record JoinClause(
            String joinType,        // "JOIN", "INNER JOIN", "LEFT JOIN"
            String entityName,      // joined entity name
            String alias,           // alias for the joined entity
            String onLeftField,     // left side of ON (e.g., "c.id")
            String onRightField     // right side of ON (e.g., "d.contact_id")
    ) {}

    public record SelectStatement(
            List<String> fields,                // backward compat: plain field names + "*"
            String entityName,
            WhereClause where,
            List<OrderByClause> orderBy,
            Integer limit,
            Integer offset,
            List<SelectField> selectFields,     // full select list including aggregates
            List<String> groupByFields,         // GROUP BY field list (null if not present)
            String entityAlias,                 // alias for FROM entity (null if not aliased)
            List<JoinClause> joins              // JOIN clauses (null or empty if no joins)
    ) {
        /** Full constructor without joins (backward compat for aggregation). */
        public SelectStatement(List<String> fields, String entityName, WhereClause where,
                               List<OrderByClause> orderBy, Integer limit, Integer offset,
                               List<SelectField> selectFields, List<String> groupByFields) {
            this(fields, entityName, where, orderBy, limit, offset, selectFields, groupByFields, null, null);
        }

        /** Backward-compatible constructor (no aggregation, no joins). */
        public SelectStatement(List<String> fields, String entityName, WhereClause where,
                               List<OrderByClause> orderBy, Integer limit, Integer offset) {
            this(fields, entityName, where, orderBy, limit, offset, null, null, null, null);
        }

        public boolean hasAggregation() {
            return selectFields != null && selectFields.stream().anyMatch(SelectField::isAggregate);
        }

        public boolean hasJoins() {
            return joins != null && !joins.isEmpty();
        }
    }

    public record WhereClause(
            List<Condition> conditions,
            List<String> logicOperators  // AND/OR between consecutive conditions
    ) {}

    public record Condition(
            String field,
            String operator,
            String value,
            String value2,           // for BETWEEN
            List<String> inValues,   // for IN (static values)
            boolean negated,         // for NOT
            SelectStatement subquery // for IN (SELECT ...) — null if not a subquery
    ) {
        /** Backward-compatible constructor (no subquery). */
        public Condition(String field, String operator, String value,
                         String value2, List<String> inValues, boolean negated) {
            this(field, operator, value, value2, inValues, negated, null);
        }
    }

    public record OrderByClause(
            String field,
            String direction  // ASC or DESC
    ) {}
}
