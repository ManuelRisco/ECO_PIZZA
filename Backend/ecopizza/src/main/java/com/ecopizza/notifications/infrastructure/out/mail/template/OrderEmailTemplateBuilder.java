package com.ecopizza.notifications.infrastructure.out.mail.template;

import com.ecopizza.ordering.application.dto.OrderCompleteDTO;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static com.ecopizza.notifications.infrastructure.out.mail.template.EmailHtmlLayoutSupport.*;

final class OrderEmailTemplateBuilder {

    String buildCustomerOrderHtml(OrderCompleteDTO order) {
        String customerName = order.getUserName() != null && !order.getUserName().isBlank()
                ? escapeHtml(order.getUserName()) : "Cliente";
        String deliveryLabel = "PICKUP".equalsIgnoreCase(order.getDeliveryType())
                ? "Recojo en tienda" : "Entrega a domicilio";
        String addressHtml = buildAddressSummaryHtml(order);
        String paymentMethod = order.getPaymentMethodName() != null && !order.getPaymentMethodName().isBlank()
                ? escapeHtml(order.getPaymentMethodName()) : "Por confirmar";
        String estimated = order.getEstimatedDelivery() != null
                ? escapeHtml(order.getEstimatedDelivery().format(DATE_TIME_FMT)) : "30 - 45 min aprox.";
        String createdDate = order.getCreatedAt() != null
                ? order.getCreatedAt().format(DATE_TIME_FMT) : LocalDateTime.now().format(DATE_TIME_FMT);

        List<String[]> metaRows = new ArrayList<>();
        metaRows.add(new String[]{"Modalidad", deliveryLabel});
        metaRows.add(new String[]{"Direcci\u00f3n / Entrega", addressHtml});
        metaRows.add(new String[]{"M\u00e9todo de pago", paymentMethod});
        metaRows.add(new String[]{"Entrega estimada", estimated});
        if (order.getNotes() != null && !order.getNotes().isBlank()) {
            metaRows.add(new String[]{"Notas", escapeHtml(order.getNotes())});
        }

        StringBuilder body = new StringBuilder();
        body.append("<p style=\"margin:0 0 16px;color:").append(COLOR_TEXT_PRIMARY).append(";\">Estimado(a) <strong>")
                .append(customerName).append("</strong>, confirmamos la recepci\u00f3n de su pedido.</p>");
        body.append(buildKeyValueBoxHtml(metaRows));
        body.append("<h2 style=\"margin:0 0 10px;font-size:15px;font-weight:700;color:")
                .append(COLOR_TEXT_PRIMARY).append(";\">Detalle de su pedido</h2>");
        body.append(buildOrderItemsTableHtml(order.getItems()));
        body.append(buildOrderTotalsHtml(order));
        body.append(buildBoletaSummaryHtml(order));

        return wrapEmailDocument(
                "Pedido #" + order.getId() + " confirmado en Eco Pizza",
                "Confirmaci\u00f3n de pedido #" + order.getId(),
                "Registrado el " + escapeHtml(createdDate),
                body.toString(),
                "Para consultas sobre el pedido #" + order.getId() + ", responda a este correo indicando su n\u00famero de orden. &middot; Eco Pizza",
                620
        );
    }

    String buildAdminOrderHtml(OrderCompleteDTO order) {
        String customerName = order.getUserName() != null && !order.getUserName().isBlank()
                ? escapeHtml(order.getUserName()) : "Usuario #" + order.getUserId();
        String customerEmail = order.getUserEmail() != null ? escapeHtml(order.getUserEmail()) : "No registrado";
        String customerPhone = order.getUserPhone() != null && !order.getUserPhone().isBlank()
                ? escapeHtml(order.getUserPhone()) : "No registrado";
        String deliveryLabel = "PICKUP".equalsIgnoreCase(order.getDeliveryType())
                ? "Recojo en tienda" : "Delivery a domicilio";
        String addressHtml = buildAddressSummaryHtml(order);
        String paymentMethod = order.getPaymentMethodName() != null && !order.getPaymentMethodName().isBlank()
                ? escapeHtml(order.getPaymentMethodName()) : "ID #" + order.getPaymentMethodId();
        String createdDate = order.getCreatedAt() != null
                ? order.getCreatedAt().format(DATE_TIME_FMT) : LocalDateTime.now().format(DATE_TIME_FMT);
        String totalText = formatMoney(order.getTotal());

        List<String[]> metaRows = new ArrayList<>();
        metaRows.add(new String[]{"Fecha y hora", escapeHtml(createdDate)});
        metaRows.add(new String[]{"Cliente", customerName + " (ID #" + order.getUserId() + ")"});
        metaRows.add(new String[]{"Correo", customerEmail});
        metaRows.add(new String[]{"Tel\u00e9fono", customerPhone});
        metaRows.add(new String[]{"Modalidad", "<strong style=\"color:" + COLOR_TEXT_PRIMARY + ";\">" + escapeHtml(deliveryLabel) + "</strong>"});
        metaRows.add(new String[]{"Direcci\u00f3n", addressHtml});
        metaRows.add(new String[]{"M\u00e9todo de pago", paymentMethod});
        if (order.getNotes() != null && !order.getNotes().isBlank()) {
            metaRows.add(new String[]{"Notas", escapeHtml(order.getNotes())});
        }

        StringBuilder body = new StringBuilder();
        body.append(buildKeyValueBoxHtml(metaRows));
        body.append("<h2 style=\"margin:0 0 10px;font-size:15px;font-weight:700;color:")
                .append(COLOR_TEXT_PRIMARY).append(";\">Detalle para preparaci\u00f3n</h2>");
        body.append(buildOrderItemsTableHtml(order.getItems()));
        body.append(buildOrderTotalsHtml(order));

        return wrapEmailDocument(
                "Nuevo pedido #" + order.getId() + " (" + totalText + ")",
                "Nuevo pedido #" + order.getId() + " &mdash; " + escapeHtml(totalText),
                "Notificaci\u00f3n operativa &middot; " + escapeHtml(createdDate),
                body.toString(),
                "Administraci\u00f3n Eco Pizza &middot; Registro interno de despacho",
                640
        );
    }

    private String buildOrderItemsTableHtml(List<OrderCompleteDTO.OrderItemCompleteDTO> items) {
        if (items == null || items.isEmpty()) {
            return "<p style=\"font-size:14px;color:" + COLOR_TEXT_MUTED + ";\">Pedido registrado sin desglose de \u00edtems.</p>";
        }

        StringBuilder rows = new StringBuilder();
        for (OrderCompleteDTO.OrderItemCompleteDTO item : items) {
            String baseName = "EXTRA".equalsIgnoreCase(item.getItemType())
                    ? (item.getExtraName() != null ? item.getExtraName() : "Complemento")
                    : (item.getPizzaName() != null ? item.getPizzaName() : "Pizza");
            StringBuilder desc = new StringBuilder("<strong>").append(escapeHtml(baseName)).append("</strong>");
            if (item.getSizeName() != null && !item.getSizeName().isBlank()) {
                desc.append(" <span style=\"color:").append(COLOR_TEXT_MUTED).append(";\">(")
                        .append(escapeHtml(item.getSizeName())).append(")</span>");
            }
            if (item.getExtras() != null && !item.getExtras().isEmpty()) {
                String extrasJoined = item.getExtras().stream()
                        .map(EmailHtmlLayoutSupport::escapeHtml)
                        .collect(Collectors.joining(", "));
                desc.append("<br><span style=\"font-size:12px;color:").append(COLOR_TEXT_MUTED)
                        .append(";\">+ Adicionales: ").append(extrasJoined).append("</span>");
            }

            rows.append("<tr>")
                    .append("<td style=\"padding:10px 8px;border-bottom:1px solid ").append(COLOR_BORDER_SUBTLE)
                    .append(";font-size:13px;color:").append(COLOR_TEXT_PRIMARY).append(";\">").append(desc).append("</td>")
                    .append("<td style=\"padding:10px 8px;border-bottom:1px solid ").append(COLOR_BORDER_SUBTLE)
                    .append(";font-size:13px;color:").append(COLOR_TEXT_PRIMARY)
                    .append(";text-align:center;font-variant-numeric:tabular-nums;\">")
                    .append(item.getQuantity() != null ? item.getQuantity() : 1).append("</td>")
                    .append("<td style=\"padding:10px 8px;border-bottom:1px solid ").append(COLOR_BORDER_SUBTLE)
                    .append(";font-size:13px;color:").append(COLOR_TEXT_SECONDARY)
                    .append(";text-align:right;font-variant-numeric:tabular-nums;white-space:nowrap;\">")
                    .append(escapeHtml(formatMoney(item.getUnitPrice()))).append("</td>")
                    .append("<td style=\"padding:10px 8px;border-bottom:1px solid ").append(COLOR_BORDER_SUBTLE)
                    .append(";font-size:13px;color:").append(COLOR_TEXT_PRIMARY)
                    .append(";text-align:right;font-weight:600;font-variant-numeric:tabular-nums;white-space:nowrap;\">")
                    .append(escapeHtml(formatMoney(item.getLineTotal()))).append("</td>")
                    .append("</tr>");
        }

        return "<table width=\"100%\" cellspacing=\"0\" cellpadding=\"0\" border=\"0\" style=\"border-collapse:collapse;margin-bottom:16px;\">"
                + "<thead><tr style=\"background-color:" + COLOR_BG_SUBTLE + ";text-align:left;\">"
                + "<th scope=\"col\" style=\"padding:10px 8px;font-size:12px;font-weight:600;color:" + COLOR_TEXT_SECONDARY + ";border-bottom:2px solid " + COLOR_BORDER_DEFAULT + ";\">Producto</th>"
                + "<th scope=\"col\" style=\"padding:10px 8px;font-size:12px;font-weight:600;color:" + COLOR_TEXT_SECONDARY + ";border-bottom:2px solid " + COLOR_BORDER_DEFAULT + ";text-align:center;\">Cant.</th>"
                + "<th scope=\"col\" style=\"padding:10px 8px;font-size:12px;font-weight:600;color:" + COLOR_TEXT_SECONDARY + ";border-bottom:2px solid " + COLOR_BORDER_DEFAULT + ";text-align:right;\">P. Unit.</th>"
                + "<th scope=\"col\" style=\"padding:10px 8px;font-size:12px;font-weight:600;color:" + COLOR_TEXT_SECONDARY + ";border-bottom:2px solid " + COLOR_BORDER_DEFAULT + ";text-align:right;\">Subtotal</th>"
                + "</tr></thead>"
                + "<tbody>" + rows + "</tbody>"
                + "</table>";
    }

    private String buildOrderTotalsHtml(OrderCompleteDTO order) {
        StringBuilder sb = new StringBuilder();
        sb.append("<table role=\"presentation\" cellspacing=\"0\" cellpadding=\"0\" border=\"0\" style=\"width:100%;max-width:300px;margin-left:auto;border-collapse:collapse;font-size:13px;\">");
        sb.append("<tr>")
                .append("<td style=\"padding:4px 0;color:").append(COLOR_TEXT_SECONDARY).append(";\">Subtotal:</td>")
                .append("<td style=\"padding:4px 0;text-align:right;color:").append(COLOR_TEXT_PRIMARY)
                .append(";font-variant-numeric:tabular-nums;\">").append(escapeHtml(formatMoney(order.getSubtotal()))).append("</td>")
                .append("</tr>");

        if (order.getDiscount() != null && order.getDiscount().compareTo(BigDecimal.ZERO) > 0) {
            String promoLabel = order.getPromoCode() != null && !order.getPromoCode().isBlank()
                    ? " (" + escapeHtml(order.getPromoCode()) + ")" : "";
            sb.append("<tr>")
                    .append("<td style=\"padding:4px 0;color:").append(COLOR_TEXT_SECONDARY).append(";\">Descuento").append(promoLabel).append(":</td>")
                    .append("<td style=\"padding:4px 0;text-align:right;color:").append(COLOR_TEXT_PRIMARY)
                    .append(";font-weight:600;font-variant-numeric:tabular-nums;\">-").append(escapeHtml(formatMoney(order.getDiscount()))).append("</td>")
                    .append("</tr>");
        }

        sb.append("<tr>")
                .append("<td style=\"padding:4px 0;color:").append(COLOR_TEXT_SECONDARY).append(";\">Costo de env\u00edo:</td>")
                .append("<td style=\"padding:4px 0;text-align:right;color:").append(COLOR_TEXT_PRIMARY)
                .append(";font-variant-numeric:tabular-nums;\">").append(escapeHtml(formatMoney(order.getDeliveryFee()))).append("</td>")
                .append("</tr>");

        sb.append("<tr>")
                .append("<td style=\"padding:10px 0 4px;border-top:2px solid ").append(COLOR_BORDER_STRONG)
                .append(";font-size:16px;font-weight:700;color:").append(COLOR_TEXT_PRIMARY).append(";\">Total:</td>")
                .append("<td style=\"padding:10px 0 4px;border-top:2px solid ").append(COLOR_BORDER_STRONG)
                .append(";font-size:16px;font-weight:700;text-align:right;color:").append(COLOR_TEXT_PRIMARY)
                .append(";font-variant-numeric:tabular-nums;\">").append(escapeHtml(formatMoney(order.getTotal()))).append("</td>")
                .append("</tr>");
        sb.append("</table>");
        return sb.toString();
    }

    private String buildAddressSummaryHtml(OrderCompleteDTO order) {
        if ("PICKUP".equalsIgnoreCase(order.getDeliveryType())) {
            return "Recojo presencial en local Eco Pizza";
        }
        List<String> parts = new ArrayList<>();
        if (order.getAddressLine1() != null && !order.getAddressLine1().isBlank()) {
            parts.add(escapeHtml(order.getAddressLine1()));
        }
        if (order.getAddressDistrict() != null && !order.getAddressDistrict().isBlank()) {
            parts.add(escapeHtml(order.getAddressDistrict()));
        }
        if (order.getAddressCity() != null && !order.getAddressCity().isBlank()) {
            parts.add(escapeHtml(order.getAddressCity()));
        }
        String joined = parts.isEmpty() ? "Direcci\u00f3n registrada en cuenta" : String.join(", ", parts);
        if (order.getAddressReference() != null && !order.getAddressReference().isBlank()) {
            joined += " <em>(Ref: " + escapeHtml(order.getAddressReference()) + ")</em>";
        }
        return joined;
    }

    private String buildBoletaSummaryHtml(OrderCompleteDTO order) {
        if (order == null || (!Boolean.TRUE.equals(order.getWantsBoleta()) && order.getBoletaNumero() == null)) {
            return "";
        }
        boolean esFactura = isFacturaOrder(order);
        String tipoTitulo = esFactura ? "Factura Electr\u00f3nica" : "Boleta de Venta Electr\u00f3nica";
        String idLabel = esFactura ? "RUC Cliente" : "DNI Cliente";
        String nameLabel = esFactura ? "Raz\u00f3n Social" : "Denominaci\u00f3n";
        String dni = order.getBoletaClienteDni() != null ? escapeHtml(order.getBoletaClienteDni()) : "--------";
        String denom = order.getBoletaClienteNombre() != null ? escapeHtml(order.getBoletaClienteNombre()) : escapeHtml(order.getUserName());

        if (order.getBoletaNumero() == null && "PENDIENTE_ENTREGA".equalsIgnoreCase(order.getBoletaEstado())) {
            List<String[]> rows = new ArrayList<>();
            rows.add(new String[]{"Comprobante", tipoTitulo + " (Pago contra entrega)"});
            rows.add(new String[]{idLabel, dni});
            rows.add(new String[]{nameLabel, denom});
            String inner = buildKeyValueRowsHtml(rows)
                    + "<p style=\"margin:10px 0 0;font-size:12px;color:" + COLOR_TEXT_MUTED
                    + ";\">La " + tipoTitulo + " SUNAT se emitir\u00e1 y enviar\u00e1 en PDF a este correo al confirmar la entrega y el pago en efectivo.</p>";
            return buildCalloutBoxHtml("Comprobante electr\u00f3nico pendiente de emisi\u00f3n", inner);
        }

        if (order.getBoletaNumero() == null && !"EMITIDA".equalsIgnoreCase(order.getBoletaEstado())) {
            return "";
        }

        String comprobante = order.getBoletaComprobante() != null
                ? escapeHtml(order.getBoletaComprobante())
                : ((esFactura ? "FFF1-" : "BBB1-") + order.getId());
        String gravada = formatMoney(order.getBoletaTotalGravada());
        String igv = formatMoney(order.getBoletaTotalIgv());
        String total = formatMoney(order.getTotal());

        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{idLabel, dni});
        rows.add(new String[]{nameLabel, denom});
        rows.add(new String[]{"Op. Gravada", escapeHtml(gravada)});
        rows.add(new String[]{"I.G.V. (18%)", escapeHtml(igv)});
        rows.add(new String[]{"Importe Total", "<strong>" + escapeHtml(total) + "</strong>"});
        if (order.getBoletaHash() != null && !order.getBoletaHash().isBlank()) {
            rows.add(new String[]{"Hash CPE", escapeHtml(order.getBoletaHash())});
        }

        StringBuilder inner = new StringBuilder();
        inner.append(buildKeyValueRowsHtml(rows));
        inner.append("<p style=\"margin:10px 0 0;font-size:12px;color:").append(COLOR_TEXT_MUTED)
                .append(";\">Se adjunta el archivo PDF oficial de su ").append(tipoTitulo).append(" a este correo.</p>");
        if (order.getBoletaPdfUrl() != null && order.getBoletaPdfUrl().startsWith("http")) {
            inner.append(buildActionButtonHtml(order.getBoletaPdfUrl(), "Descargar " + tipoTitulo + " (PDF)"));
        }

        return buildCalloutBoxHtml(tipoTitulo + " " + comprobante, inner.toString());
    }
}
