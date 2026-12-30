package com.ecopizza.notifications.infrastructure.out.mail.template;

import com.ecopizza.notifications.application.dto.StockAlertDTO;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

import static com.ecopizza.notifications.infrastructure.out.mail.template.EmailHtmlLayoutSupport.*;

final class StockAlertEmailTemplateBuilder {

    String buildStockAlertHtml(List<StockAlertDTO> alerts, boolean hasOutOfStock) {
        String title = hasOutOfStock
                ? "Alerta de inventario: stock agotado (" + alerts.size() + " \u00edtem(s))"
                : "Alerta de inventario: stock bajo m\u00ednimo (" + alerts.size() + " \u00edtem(s))";
        String nowFormatted = LocalDateTime.now().format(DATE_TIME_FMT);

        StringBuilder rows = new StringBuilder();
        for (StockAlertDTO a : alerts) {
            boolean isOut = "OUT_OF_STOCK".equalsIgnoreCase(a.getAlertLevel());
            String badgeStyle = isOut
                    ? "display:inline-block;padding:3px 8px;border-radius:4px;font-size:11px;font-weight:600;background-color:"
                            + COLOR_BORDER_STRONG + ";color:" + COLOR_BG_CARD + ";border:1px solid " + COLOR_BORDER_STRONG + ";white-space:nowrap;"
                    : "display:inline-block;padding:3px 8px;border-radius:4px;font-size:11px;font-weight:600;background-color:"
                            + COLOR_BG_OUTER + ";color:" + COLOR_TEXT_PRIMARY + ";border:1px solid " + COLOR_BORDER_DEFAULT + ";white-space:nowrap;";
            String badgeText = isOut ? "AGOTADO" : "STOCK BAJO";
            String typeLabel = switch (a.getItemType() != null ? a.getItemType().toUpperCase() : "") {
                case "INGREDIENT" -> "Insumo";
                case "EXTRA" -> "Extra";
                case "SIZE" -> "Masa";
                default -> escapeHtml(a.getItemType());
            };
            String unit = a.getUnit() != null ? escapeHtml(a.getUnit()) : "";
            String flow = escapeHtml((a.getMovementDirection() != null ? a.getMovementDirection() : "SALIDA")
                    + (a.getMovementType() != null ? " \u00b7 " + translateMovementType(a.getMovementType()) : ""));
            String reason = a.getReason() != null && !a.getReason().isBlank()
                    ? escapeHtml(a.getReason()) : "Detecci\u00f3n autom\u00e1tica por trigger SQL";

            rows.append("<tr>")
                    .append("<td style=\"padding:10px 8px;border-bottom:1px solid ").append(COLOR_BORDER_SUBTLE).append(";font-size:13px;\">")
                    .append("<strong>").append(escapeHtml(a.getItemName())).append("</strong><br>")
                    .append("<span style=\"color:").append(COLOR_TEXT_MUTED).append(";font-size:12px;\">")
                    .append(typeLabel).append(" (ID #").append(a.getItemId() != null ? a.getItemId() : 0).append(")</span></td>")
                    .append("<td style=\"padding:10px 8px;border-bottom:1px solid ").append(COLOR_BORDER_SUBTLE)
                    .append(";font-size:12px;color:").append(COLOR_TEXT_SECONDARY).append(";\">").append(flow).append("</td>")
                    .append("<td style=\"padding:10px 8px;border-bottom:1px solid ").append(COLOR_BORDER_SUBTLE)
                    .append(";font-size:13px;text-align:right;font-variant-numeric:tabular-nums;\">")
                    .append(escapeHtml(formatQuantity(a.getPreviousStock(), unit))).append(" ").append(unit).append("</td>")
                    .append("<td style=\"padding:10px 8px;border-bottom:1px solid ").append(COLOR_BORDER_SUBTLE)
                    .append(";font-size:13px;text-align:right;font-weight:700;color:").append(COLOR_TEXT_PRIMARY)
                    .append(";font-variant-numeric:tabular-nums;\">")
                    .append(escapeHtml(formatQuantity(a.getNewStock(), unit))).append(" ").append(unit).append("</td>")
                    .append("<td style=\"padding:10px 8px;border-bottom:1px solid ").append(COLOR_BORDER_SUBTLE)
                    .append(";font-size:13px;text-align:right;font-variant-numeric:tabular-nums;\">")
                    .append(escapeHtml(formatQuantity(a.getMinStock(), unit))).append(" ").append(unit).append("</td>")
                    .append("<td style=\"padding:10px 8px;border-bottom:1px solid ").append(COLOR_BORDER_SUBTLE)
                    .append(";text-align:center;\"><span style=\"").append(badgeStyle).append("\">").append(badgeText).append("</span></td>")
                    .append("<td style=\"padding:10px 8px;border-bottom:1px solid ").append(COLOR_BORDER_SUBTLE)
                    .append(";font-size:12px;color:").append(COLOR_TEXT_SECONDARY).append(";\">").append(reason).append("</td>")
                    .append("</tr>");
        }

        StringBuilder body = new StringBuilder();
        body.append("<p style=\"margin:0 0 16px;font-size:14px;color:").append(COLOR_TEXT_SECONDARY).append(";\">")
                .append("Se han detectado productos <strong>por debajo o igual al stock m\u00ednimo permitido</strong>. Gestione su reposici\u00f3n desde el m\u00f3dulo de Inventario / Kardex.</p>");
        body.append("<table width=\"100%\" cellspacing=\"0\" cellpadding=\"0\" border=\"0\" style=\"border-collapse:collapse;margin-bottom:8px;\">")
                .append("<thead><tr style=\"background-color:").append(COLOR_BG_SUBTLE).append(";text-align:left;\">")
                .append("<th scope=\"col\" style=\"padding:10px 8px;font-size:12px;font-weight:600;color:").append(COLOR_TEXT_SECONDARY).append(";border-bottom:2px solid ").append(COLOR_BORDER_DEFAULT).append(";\">\u00cdtem</th>")
                .append("<th scope=\"col\" style=\"padding:10px 8px;font-size:12px;font-weight:600;color:").append(COLOR_TEXT_SECONDARY).append(";border-bottom:2px solid ").append(COLOR_BORDER_DEFAULT).append(";\">Movimiento</th>")
                .append("<th scope=\"col\" style=\"padding:10px 8px;font-size:12px;font-weight:600;color:").append(COLOR_TEXT_SECONDARY).append(";border-bottom:2px solid ").append(COLOR_BORDER_DEFAULT).append(";text-align:right;\">Anterior</th>")
                .append("<th scope=\"col\" style=\"padding:10px 8px;font-size:12px;font-weight:600;color:").append(COLOR_TEXT_SECONDARY).append(";border-bottom:2px solid ").append(COLOR_BORDER_DEFAULT).append(";text-align:right;\">Actual</th>")
                .append("<th scope=\"col\" style=\"padding:10px 8px;font-size:12px;font-weight:600;color:").append(COLOR_TEXT_SECONDARY).append(";border-bottom:2px solid ").append(COLOR_BORDER_DEFAULT).append(";text-align:right;\">M\u00ednimo</th>")
                .append("<th scope=\"col\" style=\"padding:10px 8px;font-size:12px;font-weight:600;color:").append(COLOR_TEXT_SECONDARY).append(";border-bottom:2px solid ").append(COLOR_BORDER_DEFAULT).append(";text-align:center;\">Estado</th>")
                .append("<th scope=\"col\" style=\"padding:10px 8px;font-size:12px;font-weight:600;color:").append(COLOR_TEXT_SECONDARY).append(";border-bottom:2px solid ").append(COLOR_BORDER_DEFAULT).append(";\">Detalle</th>")
                .append("</tr></thead>")
                .append("<tbody>").append(rows).append("</tbody>")
                .append("</table>");

        return wrapEmailDocument(
                title + " - Eco Pizza",
                title,
                "Control autom\u00e1tico de inventario &middot; " + escapeHtml(nowFormatted),
                body.toString(),
                "Fecha de env\u00edo: " + escapeHtml(nowFormatted) + " &middot; No se enviar\u00e1n alertas repetidas hasta que el stock supere el m\u00ednimo.",
                740
        );
    }

    private String translateMovementType(String movementType) {
        if (movementType == null) return "";
        return switch (movementType.toUpperCase()) {
            case "SALE" -> "Venta";
            case "LOSS" -> "Merma";
            case "ADJUSTMENT" -> "Ajuste";
            case "PURCHASE" -> "Compra";
            case "RETURN" -> "Devoluci\u00f3n";
            case "DIRECT_UPDATE" -> "Edici\u00f3n directa";
            default -> movementType;
        };
    }

    private String formatQuantity(BigDecimal qty, String unit) {
        BigDecimal safe = qty != null ? qty : BigDecimal.ZERO;
        if ("und".equalsIgnoreCase(unit)) {
            return safe.setScale(0, RoundingMode.HALF_UP).toPlainString();
        }
        return safe.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
