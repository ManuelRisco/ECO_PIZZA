package com.ecopizza.notifications.application.port.in;

import com.ecopizza.notifications.application.dto.OrderEmailDispatchResultDTO;
import com.ecopizza.notifications.application.dto.StockAlertDTO;

import java.util.List;

public interface OrderNotificationUseCase {

    boolean isMailOperational();

    String resolveFromAddress();

    List<String> resolveAdminEmails();

    void sendOrderCreatedEmailsAsync(Integer orderId);

    OrderEmailDispatchResultDTO sendOrderCreatedEmails(Integer orderId);

    List<String> sendStockShortageAlertEmail(List<StockAlertDTO> alerts) throws Exception;

    boolean sendBoletaEmailForOrder(Integer orderId);

    boolean sendNotaCreditoEmailForOrder(Integer orderId);

    boolean sendPasswordResetEmail(String recipientEmail, String userName, String resetCode, int expirationMinutes);

    void sendPasswordChangedConfirmationEmailAsync(String recipientEmail, String userName);
}
