package com.ecopizza.notifications.application.port.out;

import com.ecopizza.notifications.application.dto.StockAlertDTO;
import com.ecopizza.ordering.application.dto.OrderCompleteDTO;

import java.math.BigDecimal;
import java.util.List;

public interface EmailTemplatePort {

    boolean isFacturaOrder(OrderCompleteDTO order);

    String formatMoney(BigDecimal amount);

    String buildCustomerOrderHtml(OrderCompleteDTO order);

    String buildAdminOrderHtml(OrderCompleteDTO order);

    String buildNotaCreditoEmailHtml(OrderCompleteDTO order, String ncComprobante, String boletaRef);

    String buildStockAlertHtml(List<StockAlertDTO> alerts, boolean hasOutOfStock);

    String buildPasswordResetHtml(String userName, String resetCode, int expirationMinutes);

    String buildPasswordChangedHtml(String userName);
}
