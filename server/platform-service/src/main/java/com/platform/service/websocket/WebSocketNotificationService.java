package com.platform.service.websocket;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class WebSocketNotificationService {

    private final SimpMessagingTemplate messagingTemplate;

    /**
     * Notify subscribers about a record change.
     * Topic: /topic/tenant/{tenantId}/entity/{entityId}
     */
    public void notifyRecordChange(Long tenantId, Long entityId, Long recordId, String changeType) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("type", "RECORD_CHANGE");
        payload.put("changeType", changeType);
        payload.put("entityId", entityId);
        payload.put("recordId", recordId);
        payload.put("timestamp", Instant.now().toString());

        String destination = "/topic/tenant/" + tenantId + "/entity/" + entityId;
        messagingTemplate.convertAndSend(destination, payload);
        log.debug("WebSocket: sent {} for record {} to {}", changeType, recordId, destination);
    }

    /**
     * Notify subscribers about a new comment.
     * Topic: /topic/tenant/{tenantId}/entity/{entityId}/record/{recordId}/comments
     */
    public void notifyComment(Long tenantId, Long entityId, Long recordId, Map<String, Object> commentData) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("type", "NEW_COMMENT");
        payload.put("entityId", entityId);
        payload.put("recordId", recordId);
        payload.put("comment", commentData);
        payload.put("timestamp", Instant.now().toString());

        String destination = "/topic/tenant/" + tenantId + "/entity/" + entityId
                + "/record/" + recordId + "/comments";
        messagingTemplate.convertAndSend(destination, payload);
        log.debug("WebSocket: sent NEW_COMMENT for record {} to {}", recordId, destination);
    }

    /**
     * Send a notification to a specific user.
     * Queue: /queue/user/{userId}/notifications
     */
    public void notifyUser(Long userId, Map<String, Object> notification) {
        String destination = "/queue/user/" + userId + "/notifications";
        messagingTemplate.convertAndSend(destination, notification);
        log.debug("WebSocket: sent notification to user {}", userId);
    }
}
