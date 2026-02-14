package com.platform.model.dto.notification;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NotificationCreateRequest {
    @NotNull
    private Long recipientUserId;
    @NotBlank
    private String title;
    @NotBlank
    private String message;
    private String type; // defaults to INFO
    private String actionUrl;
    private Long relatedEntityId;
    private Long relatedRecordId;
}
