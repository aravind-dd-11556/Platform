package com.platform.service.notification;

import com.platform.common.context.TenantContext;
import com.platform.model.entity.NotificationLog;
import com.platform.repository.notification.NotificationLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationLoggingService {

    private final NotificationLogRepository repository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public NotificationLog logSend(String channel, String provider, String recipient,
                                    String subject, String body) {
        NotificationLog entry = NotificationLog.builder()
                .tenantId(TenantContext.getTenantIdOrDefault())
                .channel(channel)
                .provider(provider)
                .recipient(recipient)
                .subject(subject)
                .body(body != null && body.length() > 2000 ? body.substring(0, 2000) : body)
                .status("PENDING")
                .build();
        return repository.save(entry);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markSent(Long logId, String providerId) {
        repository.findById(logId).ifPresent(entry -> {
            entry.setStatus("SENT");
            entry.setProviderId(providerId);
            repository.save(entry);
        });
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(Long logId, String errorMessage) {
        repository.findById(logId).ifPresent(entry -> {
            entry.setStatus("FAILED");
            entry.setErrorMessage(errorMessage);
            repository.save(entry);
        });
    }
}
