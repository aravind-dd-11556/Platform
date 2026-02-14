package com.platform.model.dto.comment;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommentResponse {
    private Long id;
    private Long entityId;
    private Long recordId;
    private Long parentId;
    private String content;
    private String contentType;
    private Boolean isInternal;
    private Long createdBy;
    private String createdByUsername;
    private String createdAt;
    private String updatedAt;
}
