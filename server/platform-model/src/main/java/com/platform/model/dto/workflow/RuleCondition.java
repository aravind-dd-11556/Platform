package com.platform.model.dto.workflow;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RuleCondition {
    private String field;
    private String operator;
    private String value;
    private String value2; // for BETWEEN operator
}
