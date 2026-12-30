package com.ecopizza.notifications.infrastructure.out.mail;

import com.ecopizza.notifications.application.port.out.EmailSenderPort;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Adaptador HTTP (puerto HTTPS 443) de Brevo para envío de correos en entornos donde SMTP está bloqueado (Render Free).
 */
@Component
@ConditionalOnProperty(name = "app.mail.provider", havingValue = "brevo")
public class BrevoHttpEmailSenderAdapter implements EmailSenderPort {

    private static final Logger log = LoggerFactory.getLogger(BrevoHttpEmailSenderAdapter.class);
    private static final String DEFAULT_BREVO_API_URL = "https://api.brevo.com/v3/smtp/email";

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    @Value("${app.mail.enabled:true}")
    private boolean mailEnabled = true;

    @Value("${app.mail.from:}")
    private String configuredFrom;

    @Value("${spring.mail.username:}")
    private String mailUsername;

    @Value("${app.mail.brevo.api-url:" + DEFAULT_BREVO_API_URL + "}")
    private String brevoApiUrl = DEFAULT_BREVO_API_URL;

    @Value("${app.mail.brevo.api-key:}")
    private String brevoApiKey;

    @PostConstruct
    public void logStartupStatus() {
        if (!mailEnabled) {
            log.info("MAIL_ENABLED=false; envío por Brevo HTTP desactivado.");
            return;
        }
        if (brevoApiKey == null || brevoApiKey.isBlank()) {
            log.warn("MAIL_PROVIDER=brevo está activo, pero BREVO_API_KEY no está configurado.");
        } else if (resolveFromAddress() == null) {
            log.warn("MAIL_PROVIDER=brevo está activo, pero MAIL_FROM / MAIL_USERNAME no está configurado.");
        } else {
            log.info("Adaptador de correo Brevo HTTP (HTTPS 443) inicializado para remitente {}.", resolveFromAddress());
        }
    }

    @Override
    public boolean isOperational() {
        String sender = resolveFromAddress();
        return mailEnabled
                && brevoApiKey != null && !brevoApiKey.isBlank()
                && sender != null && !sender.isBlank();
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
        sendHtmlWithAttachment(toAddresses, fromDisplayName, subject, htmlBody, null, null, null);
    }

    @Override
    public void sendHtmlWithAttachment(List<String> toAddresses,
                                         String fromDisplayName,
                                         String subject,
                                         String htmlBody,
                                         String attachmentFilename,
                                         byte[] attachmentBytes,
                                         String contentType) throws Exception {
        if (!isOperational()) {
            throw new IllegalStateException("Brevo HTTP no está operativo: verifica MAIL_ENABLED, MAIL_FROM y BREVO_API_KEY.");
        }

        Map<String, Object> payload = buildPayload(
                resolveFromAddress(),
                fromDisplayName,
                toAddresses,
                subject,
                htmlBody,
                attachmentFilename,
                attachmentBytes
        );

        String targetUrl = (brevoApiUrl == null || brevoApiUrl.isBlank())
                ? DEFAULT_BREVO_API_URL
                : brevoApiUrl.trim();
        String jsonBody = objectMapper.writeValueAsString(payload);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(targetUrl))
                .header("accept", "application/json")
                .header("content-type", "application/json")
                .header("api-key", brevoApiKey.trim())
                .timeout(Duration.ofSeconds(20))
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException("Brevo API rechazó el correo (HTTP " + response.statusCode() + "): " + response.body());
        }
    }

    Map<String, Object> buildPayload(String fromEmail,
                                     String fromDisplayName,
                                     List<String> toAddresses,
                                     String subject,
                                     String htmlBody,
                                     String attachmentFilename,
                                     byte[] attachmentBytes) {
        if (fromEmail == null || fromEmail.isBlank()) {
            throw new IllegalArgumentException("La dirección remitente (MAIL_FROM) es requerida.");
        }
        List<Map<String, String>> recipients = toAddresses == null
                ? List.of()
                : toAddresses.stream()
                .filter(addr -> addr != null && !addr.isBlank())
                .map(addr -> Map.of("email", addr.trim()))
                .toList();
        if (recipients.isEmpty()) {
            throw new IllegalArgumentException("Se requiere al menos un destinatario válido.");
        }

        String senderName = (fromDisplayName != null && !fromDisplayName.isBlank())
                ? fromDisplayName.trim()
                : "Eco Pizza";

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sender", Map.of("name", senderName, "email", fromEmail.trim()));
        payload.put("to", recipients);
        payload.put("subject", subject != null ? subject : "");
        payload.put("htmlContent", htmlBody != null ? htmlBody : "");

        if (attachmentBytes != null && attachmentBytes.length > 0
                && attachmentFilename != null && !attachmentFilename.isBlank()) {
            String base64Content = Base64.getEncoder().encodeToString(attachmentBytes);
            payload.put("attachment", List.of(Map.of(
                    "name", attachmentFilename.trim(),
                    "content", base64Content
            )));
        }

        return payload;
    }
}
