package com.ecopizza.notifications.application.usecase.email;

import com.ecopizza.notifications.application.port.out.EmailSenderPort;
import com.ecopizza.notifications.application.port.out.EmailTemplatePort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public class AuthEmailHandler {

    private static final Logger log = LoggerFactory.getLogger(AuthEmailHandler.class);

    private final EmailSenderPort emailSenderPort;
    private final EmailTemplatePort templatePort;

    public AuthEmailHandler(EmailSenderPort emailSenderPort, EmailTemplatePort templatePort) {
        this.emailSenderPort = emailSenderPort;
        this.templatePort = templatePort;
    }

    public boolean sendPasswordResetEmail(String recipientEmail, String userName, String resetCode, int expirationMinutes) {
        if (!OrderAndBillingEmailHandler.isDeliverableEmail(recipientEmail)) {
            log.warn("No se puede enviar c\u00f3digo de recuperaci\u00f3n a un correo no entregable: {}", recipientEmail);
            return false;
        }
        if (!emailSenderPort.isOperational()) {
            log.warn("Servicio de correo inactivo; c\u00f3digo de recuperaci\u00f3n generado para {}", recipientEmail);
            return false;
        }
        try {
            String subject = "C\u00f3digo de recuperaci\u00f3n de contrase\u00f1a - Eco Pizza";
            String html = templatePort.buildPasswordResetHtml(userName, resetCode, expirationMinutes);
            emailSenderPort.sendHtml(List.of(recipientEmail.trim()), "Eco Pizza Notificaciones", subject, html);
            log.info("Correo con c\u00f3digo de recuperaci\u00f3n enviado exitosamente a {}.", recipientEmail);
            return true;
        } catch (Exception ex) {
            log.error("Error al enviar correo de recuperaci\u00f3n a {}: {}", recipientEmail, ex.getMessage());
            return false;
        }
    }

    public void sendPasswordChangedConfirmation(String recipientEmail, String userName) {
        if (!OrderAndBillingEmailHandler.isDeliverableEmail(recipientEmail) || !emailSenderPort.isOperational()) {
            return;
        }
        try {
            String subject = "Tu contrase\u00f1a ha sido actualizada - Eco Pizza";
            String html = templatePort.buildPasswordChangedHtml(userName);
            emailSenderPort.sendHtml(List.of(recipientEmail.trim()), "Eco Pizza Notificaciones", subject, html);
        } catch (Exception ex) {
            log.debug("Aviso: no se pudo enviar confirmaci\u00f3n de cambio de contrase\u00f1a a {}: {}", recipientEmail, ex.getMessage());
        }
    }
}
