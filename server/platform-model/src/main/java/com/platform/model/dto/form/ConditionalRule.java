package com.platform.model.dto.form;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ConditionalRule {
    private String id;
    private String sourceField;
    private String operator; // EQUALS, NOT_EQUALS, CONTAINS, IS_EMPTY, IS_NOT_EMPTY
    private String value;
    private List<ConditionalAction> actions;
}
