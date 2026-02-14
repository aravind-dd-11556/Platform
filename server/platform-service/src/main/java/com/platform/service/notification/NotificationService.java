package com.platform.service.notification;

public interface NotificationService {

    void sendEmail(String to, String subject, String body);

    default void sendEmail(String to, String subject, String textBody, String htmlBody) {
        sendEmail(to, subject, textBody);
    }

    default void sendEmailWithAttachment(String to, String subject, String body, String attachmentName, byte[] attachment) {
        sendEmail(to, subject, body);
    }

    String getProviderType();
}
