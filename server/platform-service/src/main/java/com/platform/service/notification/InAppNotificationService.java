package com.platform.service.notification;

import com.platform.common.context.TenantContext;
import com.platform.model.dto.notification.NotificationResponse;
import com.platform.model.entity.DataNotification;
import com.platform.repository.notification.DataNotificationRepository;
import com.platform.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class InAppNotificationService {

    private final DataNotificationRepository notificationRepository;
    private final SseEmitterRegistry sseEmitterRegistry;

    private static final String DELETED = "DELETED";

    /**
     * Send an in-app notification to a specific user.
     * Called by workflow actions, approval chains, security alerts, etc.
     */
    public DataNotification send(Long tenantId, Long recipientUserId, String title, String message,
                                  String type, String sourceType, String actionUrl) {
        DataNotification notification = new DataNotification();
        notification.setTenantId(tenantId);
        notification.setEntityId(0L); // system notifications don't belong to a specific entity
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setType(type != null ? type : "INFO");
        notification.setSourceType(sourceType != null ? sourceType : "SYSTEM");
        notification.setActionUrl(actionUrl);
        notification.setRecipientUserId(recipientUserId);
        notification.setSenderUserId(SecurityUtils.getCurrentUserId());
        notification.setIsRead(0L);
        notification.setStatus("ACTIVE");

        notification = notificationRepository.save(notification);
        log.info("Sent in-app notification: id={}, recipient={}, type={}", notification.getId(), recipientUserId, type);

        // Push via SSE
        NotificationResponse response = toResponse(notification);
        sseEmitterRegistry.send(recipientUserId, response);

        return notification;
    }

    /**
     * Get paginated notifications for the current user.
     */
    @Transactional(readOnly = true)
    public Page<NotificationResponse> getNotifications(int page, int size) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long userId = SecurityUtils.getCurrentUserId();
        Page<DataNotification> notifications = notificationRepository.findByRecipient(
                tenantId, userId, DELETED, PageRequest.of(page, size));
        return notifications.map(this::toResponse);
    }

    /**
     * Get unread notification count for the current user.
     */
    @Transactional(readOnly = true)
    public long getUnreadCount() {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long userId = SecurityUtils.getCurrentUserId();
        return notificationRepository.countUnread(tenantId, userId, DELETED);
    }

    /**
     * Mark a single notification as read.
     */
    public void markAsRead(Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long userId = SecurityUtils.getCurrentUserId();
        DataNotification notification = notificationRepository.findByIdAndRecipient(id, tenantId, userId, DELETED)
                .orElseThrow(() -> new com.platform.common.exception.EntityNotFoundException("Notification", id));
        notification.setIsRead(1L);
        notification.setReadAtEpoch(Instant.now().toEpochMilli());
        notificationRepository.save(notification);
    }

    /**
     * Mark all notifications as read for the current user.
     */
    public int markAllAsRead() {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long userId = SecurityUtils.getCurrentUserId();
        return notificationRepository.markAllAsRead(tenantId, userId, Instant.now().toEpochMilli(), DELETED);
    }

    /**
     * Soft-delete a notification.
     */
    public void delete(Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long userId = SecurityUtils.getCurrentUserId();
        DataNotification notification = notificationRepository.findByIdAndRecipient(id, tenantId, userId, DELETED)
                .orElseThrow(() -> new com.platform.common.exception.EntityNotFoundException("Notification", id));
        notification.setStatus(DELETED);
        notificationRepository.save(notification);
    }

    private NotificationResponse toResponse(DataNotification n) {
        return NotificationResponse.builder()
                .id(n.getId())
                .title(n.getTitle())
                .message(n.getMessage())
                .type(n.getType())
                .actionUrl(n.getActionUrl())
                .sourceType(n.getSourceType())
                .read(n.getIsRead() != null && n.getIsRead() == 1L)
                .readAt(n.getReadAtEpoch() != null ? Instant.ofEpochMilli(n.getReadAtEpoch()).toString() : null)
                .relatedEntityId(n.getRelatedEntityId())
                .relatedRecordId(n.getRelatedRecordId())
                .createdAt(n.getCreatedAt() != null ? n.getCreatedAt().toString() : null)
                .build();
    }
}
