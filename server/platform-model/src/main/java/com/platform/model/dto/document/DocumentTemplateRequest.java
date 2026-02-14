package com.platform.model.dto.document;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

@Data
public class DocumentTemplateRequest {
    @NotBlank
    private String name;
    private String description;
    private Long entityId;
    @NotBlank
    private String content;
    private List<String> placeholders;
    private String format;
    private String category;
}
