package com.platform.model.dto.notification;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationResponse {
    private Long id;
    private String title;
    private String message;
    private String type;
    private String actionUrl;
    private String sourceType;
    private boolean read;
    private String readAt;
    private Long relatedEntityId;
    private Long relatedRecordId;
    private String createdAt;
}
