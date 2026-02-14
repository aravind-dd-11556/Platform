package com.platform.model.dto.document;

import lombok.Data;

import java.util.Map;

@Data
public class TemplateFillRequest {
    private Long recordId;
    private Map<String, String> additionalValues;
}
