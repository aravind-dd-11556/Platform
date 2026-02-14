package com.platform.model.dto.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EventResponse {
    private String id;
    private Long tenantId;
    private Long userId;
    private String eventType;
    private String eventStatus;
    private String source;
    private Long entityId;
    private Long recordId;
    private Map<String, Object> payload;
    private Map<String, Object> metadata;
    private String correlationId;
    private String errorMessage;
    private Integer retryCount;
    private String createdAt;
    private String publishedAt;
}
