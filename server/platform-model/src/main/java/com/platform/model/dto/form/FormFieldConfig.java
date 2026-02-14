package com.platform.model.dto.form;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FormFieldConfig {
    private String fieldName;
    private String label;
    private String placeholder;
    private String helpText;
    private Boolean required;
    private Integer page;
    private Integer order;
    private String width; // "full" or "half"
    private String defaultValue;
    private Boolean hidden;
}
