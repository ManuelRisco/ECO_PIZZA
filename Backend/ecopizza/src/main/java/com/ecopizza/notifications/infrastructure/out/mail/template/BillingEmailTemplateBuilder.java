package com.ecopizza.notifications.infrastructure.out.mail.template;

import com.ecopizza.ordering.application.dto.OrderCompleteDTO;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static com.ecopizza.notifications.infrastructure.out.mail.template.EmailHtmlLayoutSupport.*;

final class BillingEmailTemplateBuilder {

    String buildNotaCreditoEmailHtml(OrderCompleteDTO order, String ncComprobante, String boletaRef) {
        boolean esFactura = isFacturaOrder(order);
        String docLong = esFactura ? "Factura Electr\u00f3nica" : "Boleta de Venta Electr\u00f3nica";
        String docShort = esFactura ? "Factura" : "Boleta";
        String idDocLabel = esFactura ? "RUC Cliente" : "DNI Cliente";
        String customerName = order.getUserName() != null && !order.getUserName().isBlank()
                ? escapeHtml(order.getUserName()) : "Cliente";
        String dni = order.getBoletaClienteDni() != null ? escapeHtml(order.getBoletaClienteDni()) : "--------";
        String motivo = order.getNcMotivo() != null && !order.getNcMotivo().isBlank()
                ? escapeHtml(order.getNcMotivo()) : "Anulaci\u00f3n de la operaci\u00f3n";
        String fecha = (order.getNcEmitidaAt() != null ? order.getNcEmitidaAt() : LocalDateTime.now()).format(DATE_TIME_FMT);

        List<String[]> calloutRows = new ArrayList<>();
        calloutRows.add(new String[]{"Documento modificado", escapeHtml(docShort + " " + boletaRef)});
        calloutRows.add(new String[]{"Tipo de nota", "01 - Anulaci\u00f3n de la operaci\u00f3n"});
        calloutRows.add(new String[]{"Motivo", motivo});
        calloutRows.add(new String[]{idDocLabel, dni});
        calloutRows.add(new String[]{"Importe total anulado", escapeHtml(formatMoney(order.getTotal()))});

        StringBuilder inner = new StringBuilder();
        inner.append(buildKeyValueRowsHtml(calloutRows));
        if (order.getNcPdfUrl() != null && order.getNcPdfUrl().startsWith("http")) {
            inner.append(buildActionButtonHtml(order.getNcPdfUrl(), "Descargar Nota de Cr\u00e9dito (PDF)"));
        }

        StringBuilder body = new StringBuilder();
        body.append("<p style=\"margin:0 0 14px;color:").append(COLOR_TEXT_PRIMARY).append(";\">Estimado(a) <strong>")
                .append(customerName).append("</strong>,</p>");
        body.append("<p style=\"margin:0 0 18px;color:").append(COLOR_TEXT_SECONDARY)
                .append(";\">Le informamos que se ha emitido la <strong>Nota de Cr\u00e9dito Electr\u00f3nica ")
                .append(escapeHtml(ncComprobante)).append("</strong>, anulando su ").append(docLong)
                .append(" <strong>").append(escapeHtml(boletaRef)).append("</strong> ante SUNAT.</p>");
        body.append(buildCalloutBoxHtml("Resumen de anulaci\u00f3n SUNAT", inner.toString()));
        body.append("<p style=\"margin:18px 0 0;font-size:12px;color:").append(COLOR_TEXT_MUTED)
                .append(";\">Se adjunta el archivo PDF oficial de su Nota de Cr\u00e9dito Electr\u00f3nica a este correo.</p>");

        return wrapEmailDocument(
                "Nota de Cr\u00e9dito Electr\u00f3nica " + ncComprobante + " emitida para el pedido #" + order.getId(),
                "Nota de Cr\u00e9dito Electr\u00f3nica " + escapeHtml(ncComprobante),
                "Emitida el " + escapeHtml(fecha) + " &middot; Pedido #" + order.getId(),
                body.toString(),
                "Facturaci\u00f3n Electr\u00f3nica Eco Pizza &middot; Documento tributario emitido ante SUNAT",
                620
        );
    }
}
