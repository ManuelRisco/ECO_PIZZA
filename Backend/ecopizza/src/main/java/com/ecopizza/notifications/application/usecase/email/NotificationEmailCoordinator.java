package com.ecopizza.notifications.application.usecase.email;

import com.ecopizza.notifications.application.dto.OrderEmailDispatchResultDTO;
import com.ecopizza.notifications.application.dto.StockAlertDTO;
import com.ecopizza.notifications.application.port.in.OrderNotificationUseCase;
import com.ecopizza.shared.domain.port.out.AsyncTaskPort;

import java.util.List;

public class NotificationEmailCoordinator implements OrderNotificationUseCase {

    private final OrderAndBillingEmailHandler orderAndBillingEmailHandler;
    private final AuthEmailHandler authEmailHandler;
    private final AsyncTaskPort asyncTaskPort;

    public NotificationEmailCoordinator(OrderAndBillingEmailHandler orderAndBillingEmailHandler,
                                        AuthEmailHandler authEmailHandler,
                                        AsyncTaskPort asyncTaskPort) {
        this.orderAndBillingEmailHandler = orderAndBillingEmailHandler;
        this.authEmailHandler = authEmailHandler;
        this.asyncTaskPort = asyncTaskPort;
    }

    @Override
    public boolean isMailOperational() {
        return orderAndBillingEmailHandler.isMailOperational();
    }

    @Override
    public String resolveFromAddress() {
        return orderAndBillingEmailHandler.resolveFromAddress();
    }

    @Override
    public List<String> resolveAdminEmails() {
        return orderAndBillingEmailHandler.resolveAdminEmails();
    }

    @Override
    public void sendOrderCreatedEmailsAsync(Integer orderId) {
        asyncTaskPort.executeAsync(() -> sendOrderCreatedEmails(orderId));
    }

    @Override
    public OrderEmailDispatchResultDTO sendOrderCreatedEmails(Integer orderId) {
        return orderAndBillingEmailHandler.sendOrderCreatedEmails(orderId);
    }

    @Override
    public List<String> sendStockShortageAlertEmail(List<StockAlertDTO> alerts) throws Exception {
        return orderAndBillingEmailHandler.sendStockShortageAlertEmail(alerts);
    }

    @Override
    public boolean sendBoletaEmailForOrder(Integer orderId) {
        return orderAndBillingEmailHandler.sendBoletaEmailForOrder(orderId);
    }

    @Override
    public boolean sendNotaCreditoEmailForOrder(Integer orderId) {
        return orderAndBillingEmailHandler.sendNotaCreditoEmailForOrder(orderId);
    }

    @Override
    public boolean sendPasswordResetEmail(String recipientEmail, String userName, String resetCode, int expirationMinutes) {
        return authEmailHandler.sendPasswordResetEmail(recipientEmail, userName, resetCode, expirationMinutes);
    }

    @Override
    public void sendPasswordChangedConfirmationEmailAsync(String recipientEmail, String userName) {
        asyncTaskPort.executeAsync(() -> authEmailHandler.sendPasswordChangedConfirmation(recipientEmail, userName));
    }
}
