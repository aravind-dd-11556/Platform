package com.platform.model.dto.form;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FormResponse {
    private Long id;
    private String name;
    private String description;
    private String formType;
    private Long entityDefinitionId;
    private List<FormFieldConfig> fields;
    private List<FormPageConfig> pages;
    private List<ConditionalRule> conditionalRules;
    private FormSettings settings;
    private String slug;
    private Boolean isPublished;
    private Boolean isPublic;
    private Boolean allowMultipleResponses;
    private String thankYouMessage;
    private String submitButtonText;
    private Long responseCount;
    private String createdAt;
    private String updatedAt;
}
