package com.platform.service.data;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Evaluates formula expressions with field references and basic arithmetic.
 * Syntax: {fieldName} for field references, +, -, *, / operators, parentheses.
 * Example: "{quantity} * {price}" or "({subtotal} + {tax}) * 100"
 */
@Service
@Slf4j
public class FormulaEvaluatorService {

    private static final Pattern FIELD_REF = Pattern.compile("\\{(\\w+)}");

    /**
     * Evaluates a formula expression against the given field values.
     *
     * @param expression  e.g. "{quantity} * {price}"
     * @param fieldValues map of fieldName → value from the record
     * @return computed result (Long for integer, Double for decimal, or null on error)
     */
    public Object evaluate(String expression, Map<String, Object> fieldValues) {
        if (expression == null || expression.isBlank()) return null;

        try {
            // Replace {fieldName} tokens with numeric values
            String resolved = resolveFieldReferences(expression, fieldValues);
            // Evaluate the arithmetic expression
            double result = evaluateExpression(resolved);
            // Return as Long if it's a whole number
            if (result == Math.floor(result) && !Double.isInfinite(result)) {
                return (long) result;
            }
            return result;
        } catch (Exception e) {
            log.debug("Formula evaluation failed for '{}': {}", expression, e.getMessage());
            return null;
        }
    }

    private String resolveFieldReferences(String expression, Map<String, Object> fieldValues) {
        Matcher matcher = FIELD_REF.matcher(expression);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            String fieldName = matcher.group(1);
            Object value = fieldValues.get(fieldName);
            double numValue = toDouble(value);
            matcher.appendReplacement(sb, String.valueOf(numValue));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private double toDouble(Object value) {
        if (value == null) return 0.0;
        if (value instanceof Number n) return n.doubleValue();
        try {
            return Double.parseDouble(value.toString());
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    // --- Simple recursive descent parser for arithmetic expressions ---

    private int pos;
    private String expr;

    private double evaluateExpression(String expression) {
        this.expr = expression.replaceAll("\\s+", "");
        this.pos = 0;
        double result = parseAddSub();
        if (pos < expr.length()) {
            throw new IllegalArgumentException("Unexpected character: " + expr.charAt(pos));
        }
        return result;
    }

    private double parseAddSub() {
        double left = parseMulDiv();
        while (pos < expr.length()) {
            char op = expr.charAt(pos);
            if (op == '+' || op == '-') {
                pos++;
                double right = parseMulDiv();
                left = op == '+' ? left + right : left - right;
            } else {
                break;
            }
        }
        return left;
    }

    private double parseMulDiv() {
        double left = parseUnary();
        while (pos < expr.length()) {
            char op = expr.charAt(pos);
            if (op == '*' || op == '/') {
                pos++;
                double right = parseUnary();
                left = op == '*' ? left * right : left / right;
            } else {
                break;
            }
        }
        return left;
    }

    private double parseUnary() {
        if (pos < expr.length() && expr.charAt(pos) == '-') {
            pos++;
            return -parseAtom();
        }
        return parseAtom();
    }

    private double parseAtom() {
        if (pos < expr.length() && expr.charAt(pos) == '(') {
            pos++; // skip '('
            double result = parseAddSub();
            if (pos < expr.length() && expr.charAt(pos) == ')') {
                pos++; // skip ')'
            }
            return result;
        }
        // Parse number (including decimals)
        int start = pos;
        while (pos < expr.length() && (Character.isDigit(expr.charAt(pos)) || expr.charAt(pos) == '.')) {
            pos++;
        }
        if (start == pos) {
            throw new IllegalArgumentException("Expected number at position " + pos);
        }
        return Double.parseDouble(expr.substring(start, pos));
    }
}
