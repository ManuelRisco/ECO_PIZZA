package com.ecopizza.notifications.infrastructure.out.mail;

import com.ecopizza.notifications.application.port.out.EmailSenderPort;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Component
@ConditionalOnProperty(name = "app.mail.provider", havingValue = "smtp", matchIfMissing = true)
public class SmtpEmailSenderAdapter implements EmailSenderPort {

    private final JavaMailSender mailSender;

    @Value("${app.mail.enabled:true}")
    private boolean mailEnabled;

    @Value("${app.mail.from:}")
    private String configuredFrom;

    @Value("${spring.mail.username:}")
    private String mailUsername;

    public SmtpEmailSenderAdapter(ObjectProvider<JavaMailSender> mailSenderProvider) {
        this.mailSender = mailSenderProvider != null ? mailSenderProvider.getIfAvailable() : null;
    }

    @Override
    public boolean isOperational() {
        String sender = resolveFromAddress();
        return mailEnabled && mailSender != null && sender != null && !sender.isBlank();
    }

    @Override
    public String resolveFromAddress() {
        if (configuredFrom != null && !configuredFrom.isBlank()) {
            return configuredFrom.trim();
        }
        if (mailUsername != null && !mailUsername.isBlank()) {
            return mailUsername.trim();
        }
        return null;
    }

    @Override
    public void sendHtml(List<String> toAddresses, String fromDisplayName, String subject, String htmlBody) throws Exception {
        String from = resolveFromAddress();
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, false, StandardCharsets.UTF_8.name());
        helper.setFrom(new InternetAddress(from, fromDisplayName, StandardCharsets.UTF_8.name()));
        helper.setTo(toAddresses.toArray(new String[0]));
        helper.setSubject(subject);
        helper.setText(htmlBody, true);
        mailSender.send(message);
    }

    @Override
    public void sendHtmlWithAttachment(List<String> toAddresses,
                                         String fromDisplayName,
                                         String subject,
                                         String htmlBody,
                                         String attachmentFilename,
                                         byte[] attachmentBytes,
                                         String contentType) throws Exception {
        String from = resolveFromAddress();
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
        helper.setFrom(new InternetAddress(from, fromDisplayName, StandardCharsets.UTF_8.name()));
        helper.setTo(toAddresses.toArray(new String[0]));
        helper.setSubject(subject);
        helper.setText(htmlBody, true);
        if (attachmentBytes != null && attachmentBytes.length > 0 && attachmentFilename != null) {
            helper.addAttachment(attachmentFilename, new ByteArrayResource(attachmentBytes),
                    contentType != null ? contentType : "application/pdf");
        }
        mailSender.send(message);
    }
}
