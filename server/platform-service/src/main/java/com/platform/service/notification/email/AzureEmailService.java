package com.platform.service.notification.email;

import com.azure.communication.email.EmailClient;
import com.azure.communication.email.EmailClientBuilder;
import com.azure.communication.email.models.EmailMessage;
import com.azure.communication.email.models.EmailSendResult;
import com.azure.core.util.polling.SyncPoller;
import com.platform.service.notification.NotificationService;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;

@Slf4j
public class AzureEmailService implements NotificationService {

    private final EmailClient emailClient;
    private final String fromAddress;

    public AzureEmailService(Map<String, Object> config) {
        String connectionString = (String) config.get("connectionString");
        this.emailClient = new EmailClientBuilder()
                .connectionString(connectionString)
                .buildClient();
        this.fromAddress = (String) config.getOrDefault("fromAddress", "noreply@platform.local");
    }

    @Override
    public void sendEmail(String to, String subject, String body) {
        sendEmail(to, subject, body, null);
    }

    @Override
    public void sendEmail(String to, String subject, String textBody, String htmlBody) {
        EmailMessage message = new EmailMessage()
                .setSenderAddress(fromAddress)
                .setToRecipients(to)
                .setSubject(subject);

        if (htmlBody != null) {
            message.setBodyHtml(htmlBody);
        } else {
            message.setBodyPlainText(textBody != null ? textBody : "");
        }

        SyncPoller<EmailSendResult, EmailSendResult> poller = emailClient.beginSend(message);
        EmailSendResult result = poller.getFinalResult();
        log.info("Azure email sent to {} status={}", to, result.getStatus());
    }

    @Override
    public String getProviderType() {
        return "AZURE_CS";
    }
}
