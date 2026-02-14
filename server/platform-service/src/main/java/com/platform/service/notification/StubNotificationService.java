package com.platform.service.notification;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(name = "platform.notifications.enabled", havingValue = "false")
@Slf4j
public class StubNotificationService implements NotificationService {

    @Override
    public void sendEmail(String to, String subject, String body) {
        log.info("=== STUB EMAIL (notifications disabled) ===");
        log.info("To: {}", to);
        log.info("Subject: {}", subject);
        log.info("Body: {}", body);
        log.info("============================================");
    }

    @Override
    public String getProviderType() {
        return "STUB";
    }
}
