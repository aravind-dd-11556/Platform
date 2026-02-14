package com.platform.model.dto.document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DocumentActivityResponse {
    private Long id;
    private Long documentId;
    private Long userId;
    private String activityType;
    private String details;
    private String ipAddress;
    private String createdAt;
}
