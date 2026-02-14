package com.platform.api.controller.notification;

import com.platform.security.SecurityUtils;
import com.platform.service.notification.SseEmitterRegistry;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications", description = "Real-time notification stream")
public class NotificationSseController {

    private final SseEmitterRegistry sseEmitterRegistry;

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "Subscribe to real-time notifications via Server-Sent Events")
    public SseEmitter stream() {
        Long userId = SecurityUtils.getCurrentUserId();
        if (userId == null) {
            throw new com.platform.common.exception.PlatformException("Authentication required for SSE stream");
        }
        return sseEmitterRegistry.register(userId);
    }
}
