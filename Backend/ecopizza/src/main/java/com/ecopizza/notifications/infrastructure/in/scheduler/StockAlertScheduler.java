package com.ecopizza.notifications.infrastructure.in.scheduler;

import com.ecopizza.notifications.application.port.in.StockAlertNotificationUseCase;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class StockAlertScheduler {

    private final StockAlertNotificationUseCase stockAlertNotificationUseCase;

    @Value("${app.stock-alerts.poll-enabled:true}")
    private boolean pollEnabled;

    public StockAlertScheduler(StockAlertNotificationUseCase stockAlertNotificationUseCase) {
        this.stockAlertNotificationUseCase = stockAlertNotificationUseCase;
    }

    @Scheduled(fixedDelayString = "${app.stock-alerts.poll-ms:5000}", initialDelay = 6000)
    public void pollPendingStockAlerts() {
        if (!pollEnabled) {
            return;
        }
        stockAlertNotificationUseCase.processPendingAlerts(false);
    }
}
