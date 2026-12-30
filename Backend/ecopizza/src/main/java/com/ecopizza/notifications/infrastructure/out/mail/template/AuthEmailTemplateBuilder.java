package com.ecopizza.notifications.infrastructure.out.mail.template;

import java.time.LocalDateTime;

import static com.ecopizza.notifications.infrastructure.out.mail.template.EmailHtmlLayoutSupport.*;

final class AuthEmailTemplateBuilder {

    String buildPasswordResetHtml(String userName, String resetCode, int expirationMinutes) {
        String safeName = (userName != null && !userName.isBlank()) ? escapeHtml(userName.trim()) : "Cliente";
        String safeCode = escapeHtml(resetCode != null ? resetCode.trim() : "");
        String nowFormatted = LocalDateTime.now().format(DATE_TIME_FMT);
        StringBuilder body = new StringBuilder();
        body.append("<p style=\"margin:0 0 14px;color:").append(COLOR_TEXT_PRIMARY)
                .append(";\">Estimado(a) <strong>").append(safeName).append("</strong>,</p>");
        body.append("<p style=\"margin:0 0 18px;color:").append(COLOR_TEXT_SECONDARY)
                .append(";\">Recibimos una solicitud para restablecer la contrase\u00f1a de su cuenta. Ingrese el siguiente c\u00f3digo de verificaci\u00f3n en la pantalla de recuperaci\u00f3n:</p>");
        body.append("<div style=\"margin:20px 0;padding:20px;background-color:").append(COLOR_BG_SUBTLE)
                .append(";border:1px solid ").append(COLOR_BORDER_DEFAULT)
                .append(";border-radius:6px;text-align:center;\">")
                .append("<div style=\"font-size:11px;font-weight:700;text-transform:uppercase;letter-spacing:0.08em;color:")
                .append(COLOR_TEXT_MUTED).append(";margin-bottom:8px;\">C\u00f3digo de verificaci\u00f3n</div>")
                .append("<div style=\"font-size:30px;font-weight:700;letter-spacing:6px;color:")
                .append(COLOR_TEXT_PRIMARY).append(";font-variant-numeric:tabular-nums;\">").append(safeCode).append("</div>")
                .append("<div style=\"font-size:12px;color:").append(COLOR_TEXT_MUTED)
                .append(";margin-top:8px;\">V\u00e1lido por <strong>").append(expirationMinutes).append(" minutos</strong></div>")
                .append("</div>");
        body.append("<p style=\"margin:0;font-size:13px;color:").append(COLOR_TEXT_MUTED)
                .append(";\">Si no solicit\u00f3 este cambio, puede ignorar este mensaje; su contrase\u00f1a actual no ser\u00e1 modificada.</p>");

        return wrapEmailDocument(
                "C\u00f3digo de verificaci\u00f3n Eco Pizza",
                "C\u00f3digo de verificaci\u00f3n",
                "Restablecimiento de contrase\u00f1a &middot; Eco Pizza",
                body.toString(),
                "Enviado el " + escapeHtml(nowFormatted) + " &middot; Seguridad de cuentas Eco Pizza",
                560
        );
    }

    String buildPasswordChangedHtml(String userName) {
        String safeName = (userName != null && !userName.isBlank()) ? escapeHtml(userName.trim()) : "Cliente";
        String nowFormatted = LocalDateTime.now().format(DATE_TIME_FMT);
        StringBuilder body = new StringBuilder();
        body.append("<p style=\"margin:0 0 14px;color:").append(COLOR_TEXT_PRIMARY)
                .append(";\">Estimado(a) <strong>").append(safeName).append("</strong>,</p>");
        body.append("<p style=\"margin:0 0 14px;color:").append(COLOR_TEXT_SECONDARY)
                .append(";\">Le confirmamos que la contrase\u00f1a de su cuenta en <strong>Eco Pizza</strong> fue actualizada correctamente el <strong style=\"font-variant-numeric:tabular-nums;\">")
                .append(escapeHtml(nowFormatted)).append("</strong>.</p>");
        body.append("<p style=\"margin:0;font-size:13px;color:").append(COLOR_TEXT_MUTED)
                .append(";\">Si no reconoce esta operaci\u00f3n, p\u00f3ngase en contacto con soporte de inmediato.</p>");

        return wrapEmailDocument(
                "Actualizaci\u00f3n de contrase\u00f1a confirmada en Eco Pizza",
                "Contrase\u00f1a actualizada",
                "Seguridad de cuentas &middot; Eco Pizza",
                body.toString(),
                "Seguridad de cuentas Eco Pizza",
                560
        );
    }
}
