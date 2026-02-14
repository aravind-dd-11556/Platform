package com.platform.model.dto.document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DocumentTemplateResponse {
    private Long id;
    private String name;
    private String description;
    private Long entityId;
    private String content;
    private List<String> placeholders;
    private String format;
    private String category;
    private Boolean isActive;
    private String createdAt;
    private String updatedAt;
}
