package com.platform.service.oql;

import com.platform.service.oql.OqlToken.TokenType;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class OqlParser {

    private static final Set<TokenType> AGGREGATE_FUNCTIONS = Set.of(
            TokenType.COUNT, TokenType.SUM, TokenType.AVG, TokenType.MAX, TokenType.MIN);

    private final List<OqlToken> tokens;
    private int pos;

    public OqlParser(List<OqlToken> tokens) {
        this.tokens = tokens;
        this.pos = 0;
    }

    public OqlAst.SelectStatement parse() {
        OqlAst.SelectStatement stmt = parseSelectStatement();

        if (!check(TokenType.EOF)) {
            throw new OqlParseException("Unexpected token '" + current().value() + "' at position " + current().position());
        }

        return stmt;
    }

    private OqlAst.SelectStatement parseSelectStatement() {
        expect(TokenType.SELECT);
        List<OqlAst.SelectField> selectFields = parseSelectFields();

        // Build backward-compatible plain field list
        List<String> fields = new ArrayList<>();
        for (OqlAst.SelectField sf : selectFields) {
            if (sf.isAggregate()) {
                fields.add(sf.aggregate().function() + "(" + sf.aggregate().field() + ")");
            } else {
                fields.add(sf.fieldName());
            }
        }

        expect(TokenType.FROM);
        String entityName = expectIdentifier();

        // Optional entity alias: FROM Contacts c
        String entityAlias = null;
        if (check(TokenType.IDENTIFIER)) {
            entityAlias = current().value();
            advance();
        }

        // JOIN clauses: [INNER|LEFT] JOIN Entity alias ON left = right
        List<OqlAst.JoinClause> joins = new ArrayList<>();
        while (check(TokenType.JOIN) || check(TokenType.INNER) || check(TokenType.LEFT)) {
            joins.add(parseJoinClause());
        }

        OqlAst.WhereClause where = null;
        if (check(TokenType.WHERE)) {
            advance();
            where = parseWhereClause();
        }

        // GROUP BY
        List<String> groupByFields = null;
        if (check(TokenType.GROUP)) {
            advance();
            expect(TokenType.BY);
            groupByFields = parseGroupByList();
        }

        // HAVING (skip for now — parse and discard to avoid parse errors)
        if (check(TokenType.HAVING)) {
            advance();
            parseWhereClause(); // parse conditions but don't use them yet
        }

        List<OqlAst.OrderByClause> orderBy = List.of();
        if (check(TokenType.ORDER)) {
            advance();
            expect(TokenType.BY);
            orderBy = parseOrderByList();
        }

        Integer limit = null;
        if (check(TokenType.LIMIT)) {
            advance();
            limit = Integer.parseInt(expectNumber());
        }

        Integer offset = null;
        if (check(TokenType.OFFSET)) {
            advance();
            offset = Integer.parseInt(expectNumber());
        }

        return new OqlAst.SelectStatement(fields, entityName, where, orderBy, limit, offset,
                selectFields, groupByFields, entityAlias, joins.isEmpty() ? null : joins);
    }

    private OqlAst.JoinClause parseJoinClause() {
        String joinType;
        if (check(TokenType.INNER)) {
            advance();
            expect(TokenType.JOIN);
            joinType = "INNER JOIN";
        } else if (check(TokenType.LEFT)) {
            advance();
            expect(TokenType.JOIN);
            joinType = "LEFT JOIN";
        } else {
            expect(TokenType.JOIN);
            joinType = "JOIN";
        }

        String joinEntityName = expectIdentifier();
        String joinAlias = expectIdentifier();

        expect(TokenType.ON);
        String onLeft = expectQualifiedField();
        expect(TokenType.EQ);
        String onRight = expectQualifiedField();

        return new OqlAst.JoinClause(joinType, joinEntityName, joinAlias, onLeft, onRight);
    }

    private List<OqlAst.SelectField> parseSelectFields() {
        if (check(TokenType.STAR)) {
            advance();
            return List.of(OqlAst.SelectField.plain("*"));
        }

        List<OqlAst.SelectField> fields = new ArrayList<>();
        fields.add(parseSelectField());
        while (check(TokenType.COMMA)) {
            advance();
            fields.add(parseSelectField());
        }
        return fields;
    }

    private OqlAst.SelectField parseSelectField() {
        // Check for aggregate function: COUNT(...), SUM(...), etc.
        if (AGGREGATE_FUNCTIONS.contains(current().type())) {
            String function = current().value().toUpperCase();
            advance();
            expect(TokenType.LPAREN);

            String aggField;
            if (check(TokenType.STAR)) {
                aggField = "*";
                advance();
            } else {
                aggField = expectQualifiedOrPlainField();
            }
            expect(TokenType.RPAREN);

            return OqlAst.SelectField.agg(new OqlAst.AggregateExpression(function, aggField));
        }

        // Plain or qualified field (e.g., "name" or "c.name")
        return OqlAst.SelectField.plain(expectQualifiedOrPlainField());
    }

    private List<String> parseGroupByList() {
        List<String> fields = new ArrayList<>();
        fields.add(expectQualifiedOrPlainField());
        while (check(TokenType.COMMA)) {
            advance();
            fields.add(expectQualifiedOrPlainField());
        }
        return fields;
    }

    private OqlAst.WhereClause parseWhereClause() {
        List<OqlAst.Condition> conditions = new ArrayList<>();
        List<String> logicOperators = new ArrayList<>();

        conditions.add(parseCondition());

        while (check(TokenType.AND) || check(TokenType.OR)) {
            logicOperators.add(current().type() == TokenType.AND ? "AND" : "OR");
            advance();
            conditions.add(parseCondition());
        }

        return new OqlAst.WhereClause(conditions, logicOperators);
    }

    private OqlAst.Condition parseCondition() {
        boolean negated = false;
        if (check(TokenType.NOT)) {
            negated = true;
            advance();
        }

        String field = expectQualifiedOrPlainField();

        // IS NULL / IS NOT NULL
        if (check(TokenType.IS)) {
            advance();
            if (check(TokenType.NOT)) {
                advance();
                expect(TokenType.NULL);
                return new OqlAst.Condition(field, "IS_NOT_NULL", null, null, null, negated);
            } else {
                expect(TokenType.NULL);
                return new OqlAst.Condition(field, "IS_NULL", null, null, null, negated);
            }
        }

        // LIKE
        if (check(TokenType.LIKE)) {
            advance();
            String value = expectValue();
            return new OqlAst.Condition(field, "LIKE", value, null, null, negated);
        }

        // IN (val1, val2, ...) or IN (SELECT ...)
        if (check(TokenType.IN)) {
            advance();
            expect(TokenType.LPAREN);

            // Check for subquery: IN (SELECT ...)
            if (check(TokenType.SELECT)) {
                OqlAst.SelectStatement subquery = parseSelectStatement();
                expect(TokenType.RPAREN);
                return new OqlAst.Condition(field, "IN", null, null, null, negated, subquery);
            }

            // Static IN values
            List<String> inValues = new ArrayList<>();
            inValues.add(expectValue());
            while (check(TokenType.COMMA)) {
                advance();
                inValues.add(expectValue());
            }
            expect(TokenType.RPAREN);
            return new OqlAst.Condition(field, "IN", null, null, inValues, negated);
        }

        // BETWEEN val1 AND val2
        if (check(TokenType.BETWEEN)) {
            advance();
            String value1 = expectValue();
            expect(TokenType.AND);
            String value2 = expectValue();
            return new OqlAst.Condition(field, "BETWEEN", value1, value2, null, negated);
        }

        // Comparison operators: =, !=, >, <, >=, <=
        String operator = parseComparisonOperator();
        String value = expectValue();
        return new OqlAst.Condition(field, operator, value, null, null, negated);
    }

    private String parseComparisonOperator() {
        TokenType type = current().type();
        String op = switch (type) {
            case EQ -> "EQUALS";
            case NEQ -> "NOT_EQUALS";
            case GT -> "GREATER_THAN";
            case LT -> "LESS_THAN";
            case GTE -> "GREATER_THAN_OR_EQUAL";
            case LTE -> "LESS_THAN_OR_EQUAL";
            default -> throw new OqlParseException(
                    "Expected comparison operator, got '" + current().value() + "' at position " + current().position());
        };
        advance();
        return op;
    }

    private List<OqlAst.OrderByClause> parseOrderByList() {
        List<OqlAst.OrderByClause> list = new ArrayList<>();
        list.add(parseOrderByItem());
        while (check(TokenType.COMMA)) {
            advance();
            list.add(parseOrderByItem());
        }
        return list;
    }

    private OqlAst.OrderByClause parseOrderByItem() {
        String field = expectQualifiedOrPlainField();
        String direction = "ASC";
        if (check(TokenType.ASC)) {
            advance();
        } else if (check(TokenType.DESC)) {
            direction = "DESC";
            advance();
        }
        return new OqlAst.OrderByClause(field, direction);
    }

    // --- Helper methods ---

    private OqlToken current() {
        return pos < tokens.size() ? tokens.get(pos) : new OqlToken(TokenType.EOF, "", -1);
    }

    private boolean check(TokenType type) {
        return current().type() == type;
    }

    private void advance() {
        pos++;
    }

    private void expect(TokenType type) {
        if (!check(type)) {
            throw new OqlParseException(
                    "Expected " + type + ", got '" + current().value() + "' at position " + current().position());
        }
        advance();
    }

    /** Parses "alias.field" or just "field". Returns "alias.field" or "field". */
    private String expectQualifiedOrPlainField() {
        String first = expectIdentifier();
        if (check(TokenType.DOT)) {
            advance();
            String second = expectIdentifier();
            return first + "." + second;
        }
        return first;
    }

    /** Parses "alias.field" (dot required). Returns "alias.field". */
    private String expectQualifiedField() {
        String alias = expectIdentifier();
        expect(TokenType.DOT);
        String field = expectIdentifier();
        return alias + "." + field;
    }

    private String expectIdentifier() {
        if (!check(TokenType.IDENTIFIER)) {
            throw new OqlParseException(
                    "Expected identifier, got '" + current().value() + "' at position " + current().position());
        }
        String value = current().value();
        advance();
        return value;
    }

    private String expectNumber() {
        if (!check(TokenType.NUMBER_LITERAL)) {
            throw new OqlParseException(
                    "Expected number, got '" + current().value() + "' at position " + current().position());
        }
        String value = current().value();
        advance();
        return value;
    }

    private String expectValue() {
        if (check(TokenType.STRING_LITERAL) || check(TokenType.NUMBER_LITERAL)) {
            String value = current().value();
            advance();
            return value;
        }
        if (check(TokenType.IDENTIFIER)) {
            String value = current().value();
            advance();
            return value;
        }
        throw new OqlParseException(
                "Expected value, got '" + current().value() + "' at position " + current().position());
    }
}
