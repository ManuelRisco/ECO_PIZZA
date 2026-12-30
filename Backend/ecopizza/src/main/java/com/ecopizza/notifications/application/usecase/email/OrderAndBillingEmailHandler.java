package com.ecopizza.notifications.application.usecase.email;

import com.ecopizza.billing.application.port.in.ElectronicBillingUseCase;
import com.ecopizza.notifications.application.dto.OrderEmailDispatchResultDTO;
import com.ecopizza.notifications.application.dto.StockAlertDTO;
import com.ecopizza.notifications.application.port.out.EmailSenderPort;
import com.ecopizza.notifications.application.port.out.EmailTemplatePort;
import com.ecopizza.notifications.application.port.out.NotificationRecipientPort;
import com.ecopizza.ordering.application.dto.OrderCompleteDTO;
import com.ecopizza.ordering.application.port.out.OrderReadPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class OrderAndBillingEmailHandler {

    private static final Logger log = LoggerFactory.getLogger(OrderAndBillingEmailHandler.class);

    private final EmailSenderPort emailSenderPort;
    private final NotificationRecipientPort recipientPort;
    private final OrderReadPort orderReadPort;
    private final EmailTemplatePort templatePort;
    private final ElectronicBillingUseCase electronicBillingUseCase;

    public OrderAndBillingEmailHandler(EmailSenderPort emailSenderPort,
                                       NotificationRecipientPort recipientPort,
                                       OrderReadPort orderReadPort,
                                       EmailTemplatePort templatePort,
                                       ElectronicBillingUseCase electronicBillingUseCase) {
        this.emailSenderPort = emailSenderPort;
        this.recipientPort = recipientPort;
        this.orderReadPort = orderReadPort;
        this.templatePort = templatePort;
        this.electronicBillingUseCase = electronicBillingUseCase;
    }

    public boolean isMailOperational() {
        return emailSenderPort.isOperational();
    }

    public String resolveFromAddress() {
        return emailSenderPort.resolveFromAddress();
    }

    public List<String> resolveAdminEmails() {
        Set<String> recipients = new LinkedHashSet<>();
        List<String> adminEmails = recipientPort.findActiveAdminEmails();
        if (adminEmails != null) {
            for (String email : adminEmails) {
                if (isDeliverableEmail(email)) {
                    recipients.add(email.trim());
                }
            }
        }
        if (recipients.isEmpty()) {
            String fallback = resolveFromAddress();
            if (isDeliverableEmail(fallback)) {
                recipients.add(fallback);
            }
        }
        return new ArrayList<>(recipients);
    }

    public OrderEmailDispatchResultDTO sendOrderCreatedEmails(Integer orderId) {
        if (orderId == null) {
            return OrderEmailDispatchResultDTO.notSent(null);
        }
        OrderCompleteDTO order = null;
        try {
            order = orderReadPort.findCompleteOrderById(orderId).orElse(null);
        } catch (Exception ex) {
            log.warn("No se pudo cargar informaci\u00f3n completa del pedido #{}: {}", orderId, ex.getMessage());
        }

        String customerEmail = order != null && order.getUserEmail() != null ? order.getUserEmail().trim() : null;
        if (!isMailOperational()) {
            log.debug("Servicio de correo deshabilitado o sin credenciales en .env; se omite notificaci\u00f3n de pedido #{}.", orderId);
            return OrderEmailDispatchResultDTO.notSent(customerEmail);
        }
        if (order == null) {
            log.warn("No se encontr\u00f3 informaci\u00f3n del pedido #{} para enviar correos.", orderId);
            return OrderEmailDispatchResultDTO.notSent(null);
        }

        boolean customerSent = false;
        boolean adminSent = false;
        int adminCount = 0;

        if (isDeliverableEmail(customerEmail)) {
            try {
                boolean boletaEmitida = order.getBoletaNumero() != null
                        || "EMITIDA".equalsIgnoreCase(order.getBoletaEstado());
                boolean esFactura = templatePort.isFacturaOrder(order);
                String tipoDocNombre = esFactura ? "Factura Electr\u00f3nica" : "Boleta Electr\u00f3nica";
                String comprobanteLabel = order.getBoletaComprobante() != null ? order.getBoletaComprobante() : "";
                String customerSubject = boletaEmitida && !comprobanteLabel.isBlank()
                        ? "Confirmaci\u00f3n de tu Pedido #" + order.getId() + " y " + tipoDocNombre + " " + comprobanteLabel + " - Eco Pizza"
                        : "Confirmaci\u00f3n de tu Pedido #" + order.getId() + " - Eco Pizza";
                String customerHtml = templatePort.buildCustomerOrderHtml(order);

                byte[] boletaPdfBytes = null;
                String boletaFilename = null;
                if (boletaEmitida && electronicBillingUseCase != null) {
                    try {
                        boletaPdfBytes = electronicBillingUseCase.obtenerPdfBoleta(order.getId());
                        String serie = order.getBoletaSerie() != null ? order.getBoletaSerie() : (esFactura ? "FFF1" : "BBB1");
                        int num = order.getBoletaNumero() != null ? order.getBoletaNumero() : order.getId();
                        boletaFilename = String.format("%s_%s-%06d.pdf", esFactura ? "Factura" : "Boleta", serie, num);
                    } catch (Exception pdfEx) {
                        log.warn("No se pudo adjuntar el PDF del comprobante al correo del pedido #{}: {}", order.getId(), pdfEx.getMessage());
                    }
                }

                if (boletaPdfBytes != null && boletaPdfBytes.length > 0 && boletaFilename != null) {
                    emailSenderPort.sendHtmlWithAttachment(List.of(customerEmail), "Eco Pizza Facturaci\u00f3n Electr\u00f3nica",
                            customerSubject, customerHtml, boletaFilename, boletaPdfBytes, "application/pdf");
                } else {
                    emailSenderPort.sendHtml(List.of(customerEmail), "Eco Pizza Notificaciones", customerSubject, customerHtml);
                }
                customerSent = true;
                log.info("Correo de confirmaci\u00f3n del pedido #{} enviado al cliente {} (boletaAdjunta={}).",
                        order.getId(), customerEmail, boletaPdfBytes != null);
            } catch (Exception ex) {
                log.error("Error al enviar correo al cliente ({}) para pedido #{}: {}", customerEmail, orderId, ex.getMessage());
            }
        } else {
            log.warn("El cliente del pedido #{} no posee un correo v\u00e1lido entregable ({}).", order.getId(), customerEmail);
        }

        List<String> adminEmails = resolveAdminEmails();
        if (!adminEmails.isEmpty()) {
            try {
                String totalText = templatePort.formatMoney(order.getTotal());
                String adminSubject = "Nuevo Pedido #" + order.getId() + " Recibido (" + totalText + ") - Administraci\u00f3n Eco Pizza";
                String adminHtml = templatePort.buildAdminOrderHtml(order);
                emailSenderPort.sendHtml(adminEmails, "Eco Pizza Notificaciones", adminSubject, adminHtml);
                adminSent = true;
                adminCount = adminEmails.size();
                log.info("Notificaci\u00f3n administrativa del pedido #{} enviada a {} administrador(es): {}",
                        order.getId(), adminEmails.size(), adminEmails);
            } catch (Exception ex) {
                log.error("Error al enviar correo administrativo para pedido #{}: {}", orderId, ex.getMessage());
            }
        } else {
            log.warn("No se encontraron correos de administradores activos para notificar el pedido #{}.", order.getId());
        }

        return new OrderEmailDispatchResultDTO(customerSent, customerEmail, adminSent, adminCount);
    }

    public List<String> sendStockShortageAlertEmail(List<StockAlertDTO> alerts) throws Exception {
        if (alerts == null || alerts.isEmpty() || !isMailOperational()) {
            return List.of();
        }

        List<String> adminEmails = resolveAdminEmails();
        if (adminEmails.isEmpty()) {
            log.warn("No existen administradores activos con correo v\u00e1lido para recibir alerta de falta de stock.");
            return List.of();
        }

        boolean hasOutOfStock = alerts.stream().anyMatch(a -> "OUT_OF_STOCK".equalsIgnoreCase(a.getAlertLevel()));
        String subject = hasOutOfStock
                ? "URGENTE: Stock Agotado detectado en Inventario (" + alerts.size() + " producto(s) en alerta) - Eco Pizza"
                : "Alerta Consolidada de Falta de Stock (" + alerts.size() + " producto(s) bajo m\u00ednimo) - Eco Pizza";

        String html = templatePort.buildStockAlertHtml(alerts, hasOutOfStock);
        emailSenderPort.sendHtml(adminEmails, "Eco Pizza Notificaciones", subject, html);
        log.info("Alerta consolidada de falta de stock ({} productos) enviada exitosamente a administradores: {}",
                alerts.size(), adminEmails);
        return adminEmails;
    }

    public boolean sendBoletaEmailForOrder(Integer orderId) {
        if (orderId == null || !isMailOperational()) {
            return false;
        }
        OrderCompleteDTO order = orderReadPort.findCompleteOrderById(orderId).orElse(null);
        if (order == null || !isDeliverableEmail(order.getUserEmail())) {
            return false;
        }
        try {
            boolean esFactura = templatePort.isFacturaOrder(order);
            String serie = order.getBoletaSerie() != null ? order.getBoletaSerie() : (esFactura ? "FFF1" : "BBB1");
            int num = order.getBoletaNumero() != null ? order.getBoletaNumero() : orderId;
            String comprobante = order.getBoletaComprobante() != null ? order.getBoletaComprobante() : String.format("%s-%06d", serie, num);
            String tipoLabel = esFactura ? "Factura Electr\u00f3nica " : "Boleta de Venta Electr\u00f3nica ";
            String subject = tipoLabel + comprobante + " (Pedido #" + order.getId() + ") - Eco Pizza";
            String html = templatePort.buildCustomerOrderHtml(order);
            byte[] pdfBytes = electronicBillingUseCase != null ? electronicBillingUseCase.obtenerPdfBoleta(orderId) : null;
            String filename = String.format("%s_%s-%06d.pdf", esFactura ? "Factura" : "Boleta", serie, num);

            if (pdfBytes != null && pdfBytes.length > 0) {
                emailSenderPort.sendHtmlWithAttachment(List.of(order.getUserEmail().trim()),
                        "Eco Pizza Facturaci\u00f3n Electr\u00f3nica", subject, html, filename, pdfBytes, "application/pdf");
            } else {
                emailSenderPort.sendHtml(List.of(order.getUserEmail().trim()),
                        "Eco Pizza Notificaciones", subject, html);
            }
            return true;
        } catch (Exception ex) {
            log.error("Error al enviar correo con Boleta Electr\u00f3nica para pedido #{}: {}", orderId, ex.getMessage());
            return false;
        }
    }

    public boolean sendNotaCreditoEmailForOrder(Integer orderId) {
        if (orderId == null || !isMailOperational()) {
            return false;
        }
        OrderCompleteDTO order = orderReadPort.findCompleteOrderById(orderId).orElse(null);
        if (order == null || !isDeliverableEmail(order.getUserEmail()) || order.getNcNumero() == null) {
            return false;
        }
        try {
            String ncSerie = order.getNcSerie() != null ? order.getNcSerie() : "FFF1";
            int ncNum = order.getNcNumero();
            String ncComprobante = order.getNcComprobante() != null
                    ? order.getNcComprobante()
                    : String.format("%s-%06d", ncSerie, ncNum);
            boolean esFactura = templatePort.isFacturaOrder(order);
            String docShortLabel = esFactura ? "Factura " : "Boleta ";
            String boletaRef = order.getBoletaComprobante() != null
                    ? order.getBoletaComprobante()
                    : ((esFactura ? "FFF1-" : "BBB1-") + orderId);
            String subject = "Nota de Cr\u00e9dito Electr\u00f3nica " + ncComprobante
                    + " (Anulaci\u00f3n de " + docShortLabel + boletaRef + ") - Eco Pizza";
            String html = templatePort.buildNotaCreditoEmailHtml(order, ncComprobante, boletaRef);
            byte[] pdfBytes = electronicBillingUseCase != null ? electronicBillingUseCase.obtenerPdfNotaCredito(orderId) : null;
            String filename = String.format("NotaCredito_%s-%06d.pdf", ncSerie, ncNum);

            if (pdfBytes != null && pdfBytes.length > 0) {
                emailSenderPort.sendHtmlWithAttachment(List.of(order.getUserEmail().trim()),
                        "Eco Pizza Facturaci\u00f3n Electr\u00f3nica", subject, html, filename, pdfBytes, "application/pdf");
            } else {
                emailSenderPort.sendHtml(List.of(order.getUserEmail().trim()),
                        "Eco Pizza Notificaciones", subject, html);
            }
            return true;
        } catch (Exception ex) {
            log.error("Error al enviar correo con Nota de Cr\u00e9dito Electr\u00f3nica para pedido #{}: {}", orderId, ex.getMessage());
            return false;
        }
    }

    static boolean isDeliverableEmail(String email) {
        if (email == null || email.isBlank()) {
            return false;
        }
        String trimmed = email.trim().toLowerCase();
        return trimmed.contains("@")
                && !trimmed.endsWith("@t.co")
                && !trimmed.endsWith("@example.com")
                && !trimmed.endsWith("@test.local");
    }
}
