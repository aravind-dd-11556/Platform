package com.platform.service.data;

import com.platform.common.exception.ValidationException;
import com.platform.model.entity.MetaFieldDefinition;
import com.platform.model.entity.MetaValidationRule;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

@Component
public class RecordValidationService {

    public void validateCreate(Map<String, Object> fields,
                               List<MetaFieldDefinition> fieldDefs,
                               List<MetaValidationRule> rules) {
        List<String> errors = new ArrayList<>();

        Map<String, MetaFieldDefinition> fieldMap = buildFieldMap(fieldDefs);

        // Check for unknown fields
        for (String key : fields.keySet()) {
            if (!fieldMap.containsKey(key)) {
                errors.add("Unknown field: " + key);
            }
        }

        // Validate each defined field
        for (MetaFieldDefinition fieldDef : fieldDefs) {
            Object value = fields.get(fieldDef.getName());
            validateField(fieldDef, value, true, errors);
        }

        // Apply validation rules
        applyValidationRules(fields, rules, errors);

        if (!errors.isEmpty()) {
            throw new ValidationException(String.join("; ", errors));
        }
    }

    public void validateUpdate(Map<String, Object> fields,
                               List<MetaFieldDefinition> fieldDefs,
                               List<MetaValidationRule> rules) {
        List<String> errors = new ArrayList<>();

        Map<String, MetaFieldDefinition> fieldMap = buildFieldMap(fieldDefs);

        // Check for unknown fields
        for (String key : fields.keySet()) {
            if (!fieldMap.containsKey(key)) {
                errors.add("Unknown field: " + key);
            }
        }

        // Only validate provided fields
        for (Map.Entry<String, Object> entry : fields.entrySet()) {
            MetaFieldDefinition fieldDef = fieldMap.get(entry.getKey());
            if (fieldDef != null) {
                validateField(fieldDef, entry.getValue(), false, errors);
            }
        }

        // Apply validation rules
        applyValidationRules(fields, rules, errors);

        if (!errors.isEmpty()) {
            throw new ValidationException(String.join("; ", errors));
        }
    }

    private void validateField(MetaFieldDefinition fieldDef, Object value, boolean isCreate, List<String> errors) {
        String name = fieldDef.getName();
        boolean isPresent = value != null && !value.toString().isEmpty();

        // Required check (only on create)
        if (isCreate && Boolean.TRUE.equals(fieldDef.getRequired()) && !isPresent) {
            errors.add("Field '" + name + "' is required");
            return;
        }

        if (!isPresent) {
            return;
        }

        String strValue = value.toString();

        // Max length check
        if (fieldDef.getMaxLength() != null && strValue.length() > fieldDef.getMaxLength()) {
            errors.add("Field '" + name + "' exceeds maximum length of " + fieldDef.getMaxLength());
        }

        // Regex validation
        if (fieldDef.getValidationRegex() != null && !fieldDef.getValidationRegex().isEmpty()) {
            try {
                if (!Pattern.matches(fieldDef.getValidationRegex(), strValue)) {
                    errors.add("Field '" + name + "' does not match required pattern");
                }
            } catch (PatternSyntaxException e) {
                // Invalid regex in definition — skip validation
            }
        }

        // Type-specific validation
        String fieldType = fieldDef.getFieldType();
        if (fieldType != null) {
            switch (fieldType) {
                case "NUMBER", "RATING", "PROGRESS" -> validateNumeric(name, strValue, fieldDef, errors);
                case "DECIMAL", "CURRENCY", "PERCENT" -> validateDecimal(name, strValue, fieldDef, errors);
                case "EMAIL" -> validateEmail(name, strValue, errors);
                case "URL" -> validateUrl(name, strValue, errors);
                case "PHONE" -> validatePhone(name, strValue, errors);
                case "PICKLIST", "STATUS" -> validatePicklist(name, strValue, fieldDef, errors);
            }
        }
    }

    private void validateNumeric(String name, String value, MetaFieldDefinition fieldDef, List<String> errors) {
        try {
            long numValue = Long.parseLong(value);
            if (fieldDef.getMinValue() != null && numValue < fieldDef.getMinValue()) {
                errors.add("Field '" + name + "' must be at least " + fieldDef.getMinValue());
            }
            if (fieldDef.getMaxValue() != null && numValue > fieldDef.getMaxValue()) {
                errors.add("Field '" + name + "' must be at most " + fieldDef.getMaxValue());
            }
        } catch (NumberFormatException e) {
            errors.add("Field '" + name + "' must be a valid number");
        }
    }

    private void validateEmail(String name, String value, List<String> errors) {
        if (!value.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            errors.add("Field '" + name + "' must be a valid email address");
        }
    }

    private void validateUrl(String name, String value, List<String> errors) {
        if (!value.matches("^https?://.*")) {
            errors.add("Field '" + name + "' must be a valid URL");
        }
    }

    private void validateDecimal(String name, String value, MetaFieldDefinition fieldDef, List<String> errors) {
        try {
            double numValue = Double.parseDouble(value);
            if (fieldDef.getMinValue() != null && numValue < fieldDef.getMinValue()) {
                errors.add("Field '" + name + "' must be at least " + fieldDef.getMinValue());
            }
            if (fieldDef.getMaxValue() != null && numValue > fieldDef.getMaxValue()) {
                errors.add("Field '" + name + "' must be at most " + fieldDef.getMaxValue());
            }
            if (fieldDef.getDecimalPlaces() != null) {
                String[] parts = value.split("\\.");
                if (parts.length == 2 && parts[1].length() > fieldDef.getDecimalPlaces()) {
                    errors.add("Field '" + name + "' must have at most " + fieldDef.getDecimalPlaces() + " decimal places");
                }
            }
        } catch (NumberFormatException e) {
            errors.add("Field '" + name + "' must be a valid decimal number");
        }
    }

    private void validatePhone(String name, String value, List<String> errors) {
        if (!value.matches("^[+]?[\\d\\s\\-().]+$")) {
            errors.add("Field '" + name + "' must be a valid phone number");
        }
    }

    private void validatePicklist(String name, String value, MetaFieldDefinition fieldDef, List<String> errors) {
        String picklistValues = fieldDef.getPicklistValues();
        if (picklistValues != null && !picklistValues.isEmpty()) {
            String[] allowed = picklistValues.split(",");
            boolean found = false;
            for (String a : allowed) {
                if (a.trim().equals(value)) {
                    found = true;
                    break;
                }
            }
            if (!found) {
                errors.add("Field '" + name + "' must be one of: " + picklistValues);
            }
        }
    }

    private void applyValidationRules(Map<String, Object> fields, List<MetaValidationRule> rules, List<String> errors) {
        for (MetaValidationRule rule : rules) {
            String ruleType = rule.getRuleType();
            String fieldName = rule.getFieldName();
            if (ruleType == null || fieldName == null) {
                continue;
            }

            Object value = fields.get(fieldName);

            switch (ruleType) {
                case "REQUIRED" -> {
                    if (value == null || value.toString().isEmpty()) {
                        errors.add(rule.getErrorMessage() != null ? rule.getErrorMessage() : "Field '" + fieldName + "' is required");
                    }
                }
                case "REGEX" -> {
                    if (value != null && rule.getExpression() != null) {
                        try {
                            if (!Pattern.matches(rule.getExpression(), value.toString())) {
                                errors.add(rule.getErrorMessage() != null ? rule.getErrorMessage() : "Field '" + fieldName + "' validation failed");
                            }
                        } catch (PatternSyntaxException e) {
                            // Invalid regex — skip
                        }
                    }
                }
                case "RANGE" -> {
                    if (value != null && rule.getExpression() != null) {
                        try {
                            long numVal = Long.parseLong(value.toString());
                            String[] parts = rule.getExpression().split(",");
                            if (parts.length == 2) {
                                long min = Long.parseLong(parts[0].trim());
                                long max = Long.parseLong(parts[1].trim());
                                if (numVal < min || numVal > max) {
                                    errors.add(rule.getErrorMessage() != null ? rule.getErrorMessage()
                                            : "Field '" + fieldName + "' must be between " + min + " and " + max);
                                }
                            }
                        } catch (NumberFormatException e) {
                            // Not a number — skip range check
                        }
                    }
                }
            }
        }
    }

    private Map<String, MetaFieldDefinition> buildFieldMap(List<MetaFieldDefinition> fieldDefs) {
        Map<String, MetaFieldDefinition> map = new java.util.LinkedHashMap<>();
        for (MetaFieldDefinition fieldDef : fieldDefs) {
            map.put(fieldDef.getName(), fieldDef);
        }
        return map;
    }
}
