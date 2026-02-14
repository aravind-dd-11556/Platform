package com.platform.model.dto.document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DocumentUploadResponse {
    private Long id;
    private String fileName;
    private Long fileSize;
    private String mimeType;
    private String folderPath;
    private String description;
    private String[] tags;
    private Integer versionNumber;
    private Boolean isLatest;
    private Long entityId;
    private Long recordId;
    private String checksum;
    private String createdAt;
    private String updatedAt;
    private Long createdBy;
}
