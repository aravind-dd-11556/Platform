package com.platform.service.notification;

import com.platform.model.entity.NotificationLog;
import com.platform.service.notification.email.EmailServiceFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(name = "platform.notifications.enabled", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
@Slf4j
public class PlatformNotificationService implements NotificationService {

    private final EmailServiceFactory emailServiceFactory;
    private final NotificationLoggingService loggingService;

    @Override
    public void sendEmail(String to, String subject, String body) {
        NotificationService emailService = emailServiceFactory.getEmailService();
        NotificationLog logEntry = loggingService.logSend("EMAIL", emailService.getProviderType(), to, subject, body);

        try {
            emailService.sendEmail(to, subject, body);
            loggingService.markSent(logEntry.getId(), null);
        } catch (Exception e) {
            loggingService.markFailed(logEntry.getId(), e.getMessage());
            log.error("Failed to send email to {}: {}", to, e.getMessage());
        }
    }

    @Override
    public void sendEmail(String to, String subject, String textBody, String htmlBody) {
        NotificationService emailService = emailServiceFactory.getEmailService();
        NotificationLog logEntry = loggingService.logSend("EMAIL", emailService.getProviderType(), to, subject, textBody);

        try {
            emailService.sendEmail(to, subject, textBody, htmlBody);
            loggingService.markSent(logEntry.getId(), null);
        } catch (Exception e) {
            loggingService.markFailed(logEntry.getId(), e.getMessage());
            log.error("Failed to send email to {}: {}", to, e.getMessage());
        }
    }

    @Override
    public void sendEmailWithAttachment(String to, String subject, String body,
                                         String attachmentName, byte[] attachment) {
        NotificationService emailService = emailServiceFactory.getEmailService();
        NotificationLog logEntry = loggingService.logSend("EMAIL", emailService.getProviderType(), to, subject, body);

        try {
            emailService.sendEmailWithAttachment(to, subject, body, attachmentName, attachment);
            loggingService.markSent(logEntry.getId(), null);
        } catch (Exception e) {
            loggingService.markFailed(logEntry.getId(), e.getMessage());
            log.error("Failed to send email with attachment to {}: {}", to, e.getMessage());
        }
    }

    @Override
    public String getProviderType() {
        return emailServiceFactory.getEmailService().getProviderType();
    }
}
