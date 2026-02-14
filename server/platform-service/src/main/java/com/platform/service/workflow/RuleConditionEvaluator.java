package com.platform.service.workflow;

import com.platform.model.dto.workflow.RuleCondition;
import com.platform.model.enums.ConditionOperator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Component
@Slf4j
public class RuleConditionEvaluator {

    public boolean evaluate(List<RuleCondition> conditions, Map<String, Object> recordData, String logic) {
        if (conditions == null || conditions.isEmpty()) return true;

        boolean isOr = "OR".equalsIgnoreCase(logic);

        for (RuleCondition condition : conditions) {
            boolean result = evaluateSingle(condition, recordData);
            if (isOr && result) return true;
            if (!isOr && !result) return false;
        }

        return !isOr;
    }

    private boolean evaluateSingle(RuleCondition condition, Map<String, Object> recordData) {
        try {
            Object fieldValue = recordData.get(condition.getField());
            String expected = condition.getValue();
            ConditionOperator op = ConditionOperator.valueOf(condition.getOperator());

            return switch (op) {
                case EQUALS -> Objects.equals(toString(fieldValue), expected);
                case NOT_EQUALS -> !Objects.equals(toString(fieldValue), expected);
                case GREATER_THAN -> compareNumeric(fieldValue, expected) > 0;
                case LESS_THAN -> compareNumeric(fieldValue, expected) < 0;
                case GREATER_THAN_OR_EQUAL -> compareNumeric(fieldValue, expected) >= 0;
                case LESS_THAN_OR_EQUAL -> compareNumeric(fieldValue, expected) <= 0;
                case LIKE -> fieldValue != null && toString(fieldValue).toLowerCase()
                        .contains(expected != null ? expected.toLowerCase() : "");
                case IN -> evaluateIn(fieldValue, expected);
                case BETWEEN -> evaluateBetween(fieldValue, expected, condition.getValue2());
                case IS_NULL -> fieldValue == null || toString(fieldValue).isEmpty();
                case IS_NOT_NULL -> fieldValue != null && !toString(fieldValue).isEmpty();
            };
        } catch (Exception e) {
            log.warn("Failed to evaluate condition field={}, operator={}: {}",
                    condition.getField(), condition.getOperator(), e.getMessage());
            return false;
        }
    }

    private int compareNumeric(Object fieldValue, String expected) {
        BigDecimal fieldNum = toBigDecimal(fieldValue);
        BigDecimal expectedNum = toBigDecimal(expected);
        if (fieldNum == null || expectedNum == null) {
            return String.valueOf(fieldValue).compareTo(String.valueOf(expected));
        }
        return fieldNum.compareTo(expectedNum);
    }

    private boolean evaluateIn(Object fieldValue, String expected) {
        if (fieldValue == null || expected == null) return false;
        String fieldStr = toString(fieldValue);
        List<String> values = Arrays.asList(expected.split(","));
        return values.stream().map(String::trim).anyMatch(v -> v.equals(fieldStr));
    }

    private boolean evaluateBetween(Object fieldValue, String low, String high) {
        if (fieldValue == null || low == null || high == null) return false;
        BigDecimal val = toBigDecimal(fieldValue);
        BigDecimal lowNum = toBigDecimal(low);
        BigDecimal highNum = toBigDecimal(high);
        if (val == null || lowNum == null || highNum == null) {
            String fieldStr = toString(fieldValue);
            return fieldStr.compareTo(low) >= 0 && fieldStr.compareTo(high) <= 0;
        }
        return val.compareTo(lowNum) >= 0 && val.compareTo(highNum) <= 0;
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value == null) return null;
        try {
            return new BigDecimal(toString(value));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String toString(Object value) {
        return value != null ? value.toString() : "";
    }
}
