package com.ecopizza.notifications.infrastructure.out.mail.template;

import com.ecopizza.notifications.application.dto.StockAlertDTO;
import com.ecopizza.notifications.application.port.out.EmailTemplatePort;
import com.ecopizza.ordering.application.dto.OrderCompleteDTO;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class MonochromeEmailTemplateAdapter implements EmailTemplatePort {

    private final OrderEmailTemplateBuilder orderBuilder = new OrderEmailTemplateBuilder();
    private final BillingEmailTemplateBuilder billingBuilder = new BillingEmailTemplateBuilder();
    private final StockAlertEmailTemplateBuilder stockAlertBuilder = new StockAlertEmailTemplateBuilder();
    private final AuthEmailTemplateBuilder authBuilder = new AuthEmailTemplateBuilder();

    @Override
    public boolean isFacturaOrder(OrderCompleteDTO order) {
        return EmailHtmlLayoutSupport.isFacturaOrder(order);
    }

    @Override
    public String formatMoney(BigDecimal amount) {
        return EmailHtmlLayoutSupport.formatMoney(amount);
    }

    @Override
    public String buildCustomerOrderHtml(OrderCompleteDTO order) {
        return orderBuilder.buildCustomerOrderHtml(order);
    }

    @Override
    public String buildAdminOrderHtml(OrderCompleteDTO order) {
        return orderBuilder.buildAdminOrderHtml(order);
    }

    @Override
    public String buildNotaCreditoEmailHtml(OrderCompleteDTO order, String ncComprobante, String boletaRef) {
        return billingBuilder.buildNotaCreditoEmailHtml(order, ncComprobante, boletaRef);
    }

    @Override
    public String buildStockAlertHtml(List<StockAlertDTO> alerts, boolean hasOutOfStock) {
        return stockAlertBuilder.buildStockAlertHtml(alerts, hasOutOfStock);
    }

    @Override
    public String buildPasswordResetHtml(String userName, String resetCode, int expirationMinutes) {
        return authBuilder.buildPasswordResetHtml(userName, resetCode, expirationMinutes);
    }

    @Override
    public String buildPasswordChangedHtml(String userName) {
        return authBuilder.buildPasswordChangedHtml(userName);
    }
}
