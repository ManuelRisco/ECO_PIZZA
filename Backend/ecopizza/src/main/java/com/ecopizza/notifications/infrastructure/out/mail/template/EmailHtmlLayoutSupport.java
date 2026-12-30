package com.ecopizza.notifications.infrastructure.out.mail.template;

import com.ecopizza.ordering.application.dto.OrderCompleteDTO;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.List;

final class EmailHtmlLayoutSupport {

    static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    static final String MAIL_FONT = "'DM Sans', -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif";
    static final String COLOR_BG_OUTER = "#f4f4f5";
    static final String COLOR_BG_CARD = "#ffffff";
    static final String COLOR_BG_SUBTLE = "#f9fafb";
    static final String COLOR_TEXT_PRIMARY = "#111827";
    static final String COLOR_TEXT_SECONDARY = "#374151";
    static final String COLOR_TEXT_MUTED = "#52525b";
    static final String COLOR_BORDER_SUBTLE = "#e5e7eb";
    static final String COLOR_BORDER_DEFAULT = "#d4d4d8";
    static final String COLOR_BORDER_STRONG = "#111827";

    private EmailHtmlLayoutSupport() {
    }

    static boolean isFacturaOrder(OrderCompleteDTO order) {
        if (order == null) return false;
        if (Integer.valueOf(1).equals(order.getBoletaTipoComprobante())) return true;
        return order.getBoletaSerie() != null && order.getBoletaSerie().trim().toUpperCase().startsWith("F");
    }

    static String formatMoney(BigDecimal amount) {
        BigDecimal safe = amount != null ? amount : BigDecimal.ZERO;
        return "S/ " + safe.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    static String wrapEmailDocument(String preheader,
                                    String title,
                                    String subtitle,
                                    String bodyHtml,
                                    String footerNote,
                                    int maxWidthPx) {
        String safePreheader = preheader != null ? escapeHtml(preheader) : "";
        StringBuilder sb = new StringBuilder();
        sb.append("<!DOCTYPE html><html lang=\"es\"><head>");
        sb.append("<meta charset=\"UTF-8\">");
        sb.append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">");
        sb.append("<meta name=\"color-scheme\" content=\"light\">");
        sb.append("<link href=\"https://fonts.googleapis.com/css2?family=DM+Sans:wght@400;500;600;700&amp;display=swap\" rel=\"stylesheet\">");
        sb.append("</head>");
        sb.append("<body style=\"margin:0;padding:0;background-color:").append(COLOR_BG_OUTER)
                .append(";font-family:").append(MAIL_FONT)
                .append(";color:").append(COLOR_TEXT_PRIMARY)
                .append(";-webkit-font-smoothing:antialiased;\">");
        sb.append("<span style=\"display:none;max-height:0;overflow:hidden;opacity:0;mso-hide:all;\">")
                .append(safePreheader).append("</span>");
        sb.append("<table role=\"presentation\" width=\"100%\" cellspacing=\"0\" cellpadding=\"0\" border=\"0\" style=\"background-color:")
                .append(COLOR_BG_OUTER).append(";padding:24px 12px;\"><tr><td align=\"center\">");
        sb.append("<table role=\"presentation\" width=\"100%\" cellspacing=\"0\" cellpadding=\"0\" border=\"0\" style=\"max-width:")
                .append(maxWidthPx).append("px;background-color:").append(COLOR_BG_CARD)
                .append(";border:1px solid ").append(COLOR_BORDER_SUBTLE)
                .append(";border-top:3px solid ").append(COLOR_BORDER_STRONG)
                .append(";border-radius:8px;overflow:hidden;border-collapse:collapse;\">");
        sb.append("<tr><td style=\"padding:24px 28px 18px;border-bottom:1px solid ").append(COLOR_BORDER_SUBTLE).append(";\">");
        sb.append("<div style=\"font-size:12px;font-weight:700;letter-spacing:0.08em;color:")
                .append(COLOR_TEXT_MUTED).append(";text-transform:uppercase;\">ECO PIZZA</div>");
        sb.append("<h1 style=\"margin:8px 0 4px;font-size:20px;font-weight:700;color:")
                .append(COLOR_TEXT_PRIMARY).append(";line-height:1.3;font-variant-numeric:tabular-nums;\">")
                .append(title).append("</h1>");
        if (subtitle != null && !subtitle.isBlank()) {
            sb.append("<p style=\"margin:0;font-size:13px;color:").append(COLOR_TEXT_MUTED)
                    .append(";line-height:1.4;font-variant-numeric:tabular-nums;\">").append(subtitle).append("</p>");
        }
        sb.append("</td></tr>");
        sb.append("<tr><td style=\"padding:24px 28px;color:").append(COLOR_TEXT_PRIMARY)
                .append(";font-size:14px;line-height:1.6;\">").append(bodyHtml).append("</td></tr>");
        sb.append("<tr><td style=\"background-color:").append(COLOR_BG_SUBTLE)
                .append(";border-top:1px solid ").append(COLOR_BORDER_SUBTLE)
                .append(";padding:14px 28px;font-size:12px;color:").append(COLOR_TEXT_MUTED)
                .append(";line-height:1.5;\">").append(footerNote).append("</td></tr>");
        sb.append("</table></td></tr></table></body></html>");
        return sb.toString();
    }

    static String buildKeyValueBoxHtml(List<String[]> rows) {
        if (rows == null || rows.isEmpty()) {
            return "";
        }
        return "<div style=\"background-color:" + COLOR_BG_SUBTLE
                + ";border:1px solid " + COLOR_BORDER_SUBTLE
                + ";border-radius:6px;padding:12px 16px;margin-bottom:20px;\">"
                + buildKeyValueRowsHtml(rows)
                + "</div>";
    }

    static String buildKeyValueRowsHtml(List<String[]> rows) {
        if (rows == null || rows.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("<table role=\"presentation\" width=\"100%\" cellspacing=\"0\" cellpadding=\"0\" border=\"0\" style=\"border-collapse:collapse;font-size:13px;line-height:1.5;\">");
        for (String[] row : rows) {
            if (row == null || row.length < 2) continue;
            sb.append("<tr>");
            sb.append("<td style=\"padding:4px 12px 4px 0;color:").append(COLOR_TEXT_MUTED)
                    .append(";font-weight:600;vertical-align:top;width:38%;white-space:nowrap;\">")
                    .append(escapeHtml(row[0])).append(":</td>");
            sb.append("<td style=\"padding:4px 0;color:").append(COLOR_TEXT_PRIMARY)
                    .append(";vertical-align:top;font-variant-numeric:tabular-nums;\">")
                    .append(row[1]).append("</td>");
            sb.append("</tr>");
        }
        sb.append("</table>");
        return sb.toString();
    }

    static String buildCalloutBoxHtml(String heading, String innerHtml) {
        return "<div style=\"margin-top:20px;background-color:" + COLOR_BG_SUBTLE
                + ";border:1px solid " + COLOR_BORDER_DEFAULT
                + ";border-left:3px solid " + COLOR_BORDER_STRONG
                + ";border-radius:6px;padding:16px 18px;font-size:13px;color:" + COLOR_TEXT_PRIMARY + ";\">"
                + "<div style=\"margin:0 0 10px;font-size:14px;font-weight:700;color:" + COLOR_TEXT_PRIMARY + ";\">"
                + heading + "</div>"
                + innerHtml
                + "</div>";
    }

    static String buildActionButtonHtml(String url, String label) {
        if (url == null || url.isBlank()) {
            return "";
        }
        return "<div style=\"margin-top:14px;\"><a href=\"" + escapeHtml(url)
                + "\" target=\"_blank\" rel=\"noopener noreferrer\" style=\"display:inline-block;background-color:"
                + COLOR_BORDER_STRONG + ";color:" + COLOR_BG_CARD
                + ";text-decoration:none;font-weight:600;font-size:13px;padding:10px 18px;border-radius:6px;\">"
                + escapeHtml(label) + "</a></div>";
    }

    static String escapeHtml(String value) {
        if (value == null) return "";
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
