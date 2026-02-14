package com.platform.service.notification.email;

import com.platform.service.notification.NotificationService;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.ses.SesClient;
import software.amazon.awssdk.services.ses.model.*;

import jakarta.activation.DataHandler;
import jakarta.activation.DataSource;
import jakarta.mail.Session;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import jakarta.mail.util.ByteArrayDataSource;

import java.io.ByteArrayOutputStream;
import java.util.Map;
import java.util.Properties;

@Slf4j
public class SesEmailService implements NotificationService {

    private final SesClient sesClient;
    private final String fromAddress;
    private final String fromName;

    public SesEmailService(Map<String, Object> config) {
        String region = (String) config.getOrDefault("region", "us-east-1");
        String accessKeyId = (String) config.get("accessKeyId");
        String secretAccessKey = (String) config.get("secretAccessKey");

        this.sesClient = SesClient.builder()
                .region(Region.of(region))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(accessKeyId, secretAccessKey)))
                .build();

        this.fromAddress = (String) config.getOrDefault("fromAddress", "noreply@platform.local");
        this.fromName = (String) config.getOrDefault("fromName", "Platform");
    }

    @Override
    public void sendEmail(String to, String subject, String body) {
        sendEmail(to, subject, body, null);
    }

    @Override
    public void sendEmail(String to, String subject, String textBody, String htmlBody) {
        Body.Builder bodyBuilder = Body.builder();
        if (htmlBody != null) {
            bodyBuilder.html(Content.builder().charset("UTF-8").data(htmlBody).build());
        }
        if (textBody != null) {
            bodyBuilder.text(Content.builder().charset("UTF-8").data(textBody).build());
        }

        SendEmailRequest request = SendEmailRequest.builder()
                .source(fromName + " <" + fromAddress + ">")
                .destination(Destination.builder().toAddresses(to).build())
                .message(Message.builder()
                        .subject(Content.builder().charset("UTF-8").data(subject).build())
                        .body(bodyBuilder.build())
                        .build())
                .build();

        SendEmailResponse response = sesClient.sendEmail(request);
        log.info("SES email sent to {} messageId={}", to, response.messageId());
    }

    @Override
    public void sendEmailWithAttachment(String to, String subject, String body,
                                         String attachmentName, byte[] attachment) {
        try {
            Session session = Session.getDefaultInstance(new Properties());
            MimeMessage message = new MimeMessage(session);
            message.setFrom(new InternetAddress(fromAddress, fromName));
            message.setRecipient(jakarta.mail.Message.RecipientType.TO, new InternetAddress(to));
            message.setSubject(subject);

            MimeMultipart multipart = new MimeMultipart();

            MimeBodyPart textPart = new MimeBodyPart();
            textPart.setContent(body, "text/plain; charset=UTF-8");
            multipart.addBodyPart(textPart);

            MimeBodyPart attachmentPart = new MimeBodyPart();
            DataSource ds = new ByteArrayDataSource(attachment, "application/octet-stream");
            attachmentPart.setDataHandler(new DataHandler(ds));
            attachmentPart.setFileName(attachmentName);
            multipart.addBodyPart(attachmentPart);

            message.setContent(multipart);

            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            message.writeTo(outputStream);

            SendRawEmailRequest rawRequest = SendRawEmailRequest.builder()
                    .rawMessage(RawMessage.builder()
                            .data(SdkBytes.fromByteArray(outputStream.toByteArray()))
                            .build())
                    .build();

            sesClient.sendRawEmail(rawRequest);
            log.info("SES email with attachment sent to {}", to);
        } catch (Exception e) {
            throw new RuntimeException("Failed to send SES email with attachment to " + to, e);
        }
    }

    @Override
    public String getProviderType() {
        return "AWS_SES";
    }
}
