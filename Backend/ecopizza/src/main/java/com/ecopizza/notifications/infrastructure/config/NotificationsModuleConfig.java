package com.ecopizza.notifications.infrastructure.config;

import com.ecopizza.billing.application.port.in.ElectronicBillingUseCase;
import com.ecopizza.notifications.application.port.in.OrderNotificationUseCase;
import com.ecopizza.notifications.application.port.in.StockAlertNotificationUseCase;
import com.ecopizza.notifications.application.port.out.EmailSenderPort;
import com.ecopizza.notifications.application.port.out.EmailTemplatePort;
import com.ecopizza.notifications.application.port.out.NotificationRecipientPort;
import com.ecopizza.notifications.application.port.out.StockAlertStorePort;
import com.ecopizza.notifications.application.usecase.email.AuthEmailHandler;
import com.ecopizza.notifications.application.usecase.email.NotificationEmailCoordinator;
import com.ecopizza.notifications.application.usecase.email.OrderAndBillingEmailHandler;
import com.ecopizza.notifications.application.usecase.stockalert.StockAlertBatchService;
import com.ecopizza.ordering.application.port.out.OrderReadPort;
import com.ecopizza.shared.domain.port.out.AsyncTaskPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

@Configuration
public class NotificationsModuleConfig {

    @Bean
    public OrderNotificationUseCase orderNotificationUseCase(
            EmailSenderPort emailSenderPort,
            NotificationRecipientPort recipientPort,
            OrderReadPort orderReadPort,
            EmailTemplatePort templatePort,
            AsyncTaskPort asyncTaskPort,
            @Lazy @Autowired(required = false) ElectronicBillingUseCase electronicBillingUseCase) {
        OrderAndBillingEmailHandler orderAndBillingHandler = new OrderAndBillingEmailHandler(
                emailSenderPort, recipientPort, orderReadPort, templatePort, electronicBillingUseCase);
        AuthEmailHandler authHandler = new AuthEmailHandler(emailSenderPort, templatePort);
        return new NotificationEmailCoordinator(orderAndBillingHandler, authHandler, asyncTaskPort);
    }

    @Bean
    public StockAlertNotificationUseCase stockAlertNotificationUseCase(
            StockAlertStorePort stockAlertStore,
            OrderNotificationUseCase orderNotificationUseCase,
            AsyncTaskPort asyncTaskPort,
            @Value("${app.stock-alerts.batch-window-seconds:60}") int batchWindowSeconds) {
        return new StockAlertBatchService(
                stockAlertStore, orderNotificationUseCase, asyncTaskPort, batchWindowSeconds);
    }
}
