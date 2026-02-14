package com.platform.service.notification.email;

import com.platform.service.notification.NotificationService;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;

import java.util.Map;
import java.util.Properties;

@Slf4j
public class SmtpEmailService implements NotificationService {

    private final JavaMailSender mailSender;
    private final String fromAddress;
    private final String fromName;

    public SmtpEmailService(Map<String, Object> config) {
        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost((String) config.getOrDefault("host", "localhost"));
        sender.setPort(((Number) config.getOrDefault("port", 25)).intValue());

        String username = (String) config.get("username");
        String password = (String) config.get("password");
        if (username != null) {
            sender.setUsername(username);
            sender.setPassword(password);
        }

        Properties props = sender.getJavaMailProperties();
        props.put("mail.transport.protocol", "smtp");

        Object useTls = config.getOrDefault("useTls", false);
        boolean tls = useTls instanceof Boolean ? (Boolean) useTls : Boolean.parseBoolean(useTls.toString());
        if (tls) {
            props.put("mail.smtp.starttls.enable", "true");
            props.put("mail.smtp.starttls.required", "true");
        }

        props.put("mail.smtp.connectiontimeout", "10000");
        props.put("mail.smtp.timeout", "10000");

        this.mailSender = sender;
        this.fromAddress = (String) config.getOrDefault("fromAddress", "noreply@platform.local");
        this.fromName = (String) config.getOrDefault("fromName", "Platform");
    }

    @Override
    public void sendEmail(String to, String subject, String body) {
        sendEmail(to, subject, body, null);
    }

    @Override
    public void sendEmail(String to, String subject, String textBody, String htmlBody) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
            helper.setFrom(fromAddress, fromName);
            helper.setTo(to);
            helper.setSubject(subject);

            if (htmlBody != null) {
                helper.setText(textBody != null ? textBody : "", htmlBody);
            } else {
                helper.setText(textBody != null ? textBody : "");
            }

            mailSender.send(message);
            log.info("SMTP email sent to {}", to);
        } catch (Exception e) {
            throw new RuntimeException("Failed to send SMTP email to " + to, e);
        }
    }

    @Override
    public void sendEmailWithAttachment(String to, String subject, String body,
                                         String attachmentName, byte[] attachment) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromAddress, fromName);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(body);
            helper.addAttachment(attachmentName, new ByteArrayResource(attachment));

            mailSender.send(message);
            log.info("SMTP email with attachment sent to {}", to);
        } catch (Exception e) {
            throw new RuntimeException("Failed to send SMTP email with attachment to " + to, e);
        }
    }

    @Override
    public String getProviderType() {
        return "SMTP";
    }
}
