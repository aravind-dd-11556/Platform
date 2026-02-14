package com.platform.service.comment;

import com.platform.common.context.TenantContext;
import com.platform.common.exception.EntityNotFoundException;
import com.platform.common.exception.PlatformException;
import com.platform.model.dto.comment.CommentCreateRequest;
import com.platform.model.dto.comment.CommentResponse;
import com.platform.model.dto.comment.CommentUpdateRequest;
import com.platform.model.entity.Comment;
import com.platform.repository.acl.AclUserRepository;
import com.platform.repository.comment.CommentRepository;
import com.platform.security.SecurityUtils;
import com.platform.service.websocket.WebSocketNotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class CommentService {

    private final CommentRepository commentRepository;
    private final AclUserRepository userRepository;
    private final WebSocketNotificationService webSocketNotificationService;

    private static final String DELETED = "DELETED";

    public CommentResponse create(Long entityId, Long recordId, CommentCreateRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long userId = SecurityUtils.getCurrentUserId();

        Comment comment = Comment.builder()
                .tenantId(tenantId)
                .entityId(entityId)
                .recordId(recordId)
                .parentId(request.getParentId())
                .content(request.getContent())
                .contentType(request.getContentType() != null ? request.getContentType() : "TEXT")
                .isInternal(request.getIsInternal() != null ? request.getIsInternal() : false)
                .createdBy(userId)
                .updatedBy(userId)
                .build();

        Comment saved = commentRepository.save(comment);
        log.info("Created comment id={} on entity={}, record={} by user={}", saved.getId(), entityId, recordId, userId);

        CommentResponse response = toResponse(saved);
        try {
            webSocketNotificationService.notifyComment(tenantId, entityId, recordId,
                    Map.of("id", response.getId(), "content", response.getContent(),
                            "createdBy", response.getCreatedBy(),
                            "createdAt", response.getCreatedAt() != null ? response.getCreatedAt() : ""));
        } catch (Exception e) {
            log.warn("Failed to send WebSocket comment notification: {}", e.getMessage());
        }
        return response;
    }

    @Transactional(readOnly = true)
    public Page<CommentResponse> list(Long entityId, Long recordId, int page, int size) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Page<Comment> comments = commentRepository
                .findByTenantIdAndEntityIdAndRecordIdAndStatusNotOrderByCreatedAtDesc(
                        tenantId, entityId, recordId, DELETED, PageRequest.of(page, size));
        // Batch-load usernames for all comment authors
        Map<Long, String> usernameCache = loadUsernames(tenantId, comments.getContent());
        return comments.map(c -> toResponse(c, usernameCache));
    }

    public CommentResponse update(Long commentId, CommentUpdateRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long userId = SecurityUtils.getCurrentUserId();

        Comment comment = findComment(commentId, tenantId);

        // Only the author or ADMIN can edit
        if (!comment.getCreatedBy().equals(userId) && !SecurityUtils.hasRole("ADMIN")) {
            throw new PlatformException("You can only edit your own comments");
        }

        comment.setContent(request.getContent());
        comment.setUpdatedBy(userId);
        Comment saved = commentRepository.save(comment);
        log.info("Updated comment id={} by user={}", commentId, userId);
        return toResponse(saved);
    }

    public void delete(Long commentId) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long userId = SecurityUtils.getCurrentUserId();

        Comment comment = findComment(commentId, tenantId);

        // Only the author or ADMIN can delete
        if (!comment.getCreatedBy().equals(userId) && !SecurityUtils.hasRole("ADMIN")) {
            throw new PlatformException("You can only delete your own comments");
        }

        comment.setStatus(DELETED);
        comment.setUpdatedBy(userId);
        commentRepository.save(comment);
        log.info("Deleted comment id={} by user={}", commentId, userId);
    }

    private Comment findComment(Long commentId, Long tenantId) {
        return commentRepository.findByIdAndTenantIdAndStatusNot(commentId, tenantId, DELETED)
                .orElseThrow(() -> new EntityNotFoundException("Comment", commentId));
    }

    private Map<Long, String> loadUsernames(Long tenantId, List<Comment> comments) {
        Map<Long, String> cache = new HashMap<>();
        for (Comment c : comments) {
            Long uid = c.getCreatedBy();
            if (uid != null && !cache.containsKey(uid)) {
                userRepository.findByIdAndTenantIdAndStatusNot(uid, tenantId, DELETED)
                        .ifPresent(user -> cache.put(uid, user.getUsername()));
            }
        }
        return cache;
    }

    private CommentResponse toResponse(Comment comment) {
        return toResponse(comment, Map.of());
    }

    private CommentResponse toResponse(Comment comment, Map<Long, String> usernameCache) {
        return CommentResponse.builder()
                .id(comment.getId())
                .entityId(comment.getEntityId())
                .recordId(comment.getRecordId())
                .parentId(comment.getParentId())
                .content(comment.getContent())
                .contentType(comment.getContentType())
                .isInternal(comment.getIsInternal())
                .createdBy(comment.getCreatedBy())
                .createdByUsername(usernameCache.getOrDefault(comment.getCreatedBy(), null))
                .createdAt(comment.getCreatedAt() != null ? comment.getCreatedAt().toString() : null)
                .updatedAt(comment.getUpdatedAt() != null ? comment.getUpdatedAt().toString() : null)
                .build();
    }
}
