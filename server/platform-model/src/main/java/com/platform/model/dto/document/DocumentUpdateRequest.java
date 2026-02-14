package com.platform.model.dto.document;

import lombok.Data;

@Data
public class DocumentUpdateRequest {
    private String description;
    private String folderPath;
    private String[] tags;
}
