package com.platform.model.dto.form;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FormRequest {
    private String name;
    private String description;
    private String formType; // FORM or SURVEY
    private Long entityDefinitionId;
    private List<FormFieldConfig> fields;
    private List<FormPageConfig> pages;
    private List<ConditionalRule> conditionalRules;
    private FormSettings settings;
    private Boolean isPublic;
    private Boolean allowMultipleResponses;
    private String thankYouMessage;
    private String submitButtonText;
}
