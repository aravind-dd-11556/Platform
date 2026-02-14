package com.platform.service.notification.email;

import com.platform.service.notification.NotificationService;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class LogEmailService implements NotificationService {

    @Override
    public void sendEmail(String to, String subject, String body) {
        log.info("=== LOG EMAIL ===");
        log.info("To: {}", to);
        log.info("Subject: {}", subject);
        log.info("Body: {}", body);
        log.info("=================");
    }

    @Override
    public void sendEmail(String to, String subject, String textBody, String htmlBody) {
        log.info("=== LOG EMAIL (HTML) ===");
        log.info("To: {}", to);
        log.info("Subject: {}", subject);
        log.info("Text: {}", textBody);
        log.info("HTML length: {}", htmlBody != null ? htmlBody.length() : 0);
        log.info("========================");
    }

    @Override
    public void sendEmailWithAttachment(String to, String subject, String body,
                                         String attachmentName, byte[] attachment) {
        log.info("=== LOG EMAIL (Attachment) ===");
        log.info("To: {}", to);
        log.info("Subject: {}", subject);
        log.info("Body: {}", body);
        log.info("Attachment: {} ({} bytes)", attachmentName, attachment != null ? attachment.length : 0);
        log.info("==============================");
    }

    @Override
    public String getProviderType() {
        return "LOG";
    }
}
