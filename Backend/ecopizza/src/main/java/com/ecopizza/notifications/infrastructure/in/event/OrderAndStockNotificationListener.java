package com.ecopizza.notifications.infrastructure.in.event;

import com.ecopizza.inventory.domain.event.InventoryStockChangedEvent;
import com.ecopizza.notifications.application.port.in.StockAlertNotificationUseCase;
import com.ecopizza.ordering.domain.event.OrderPlacedEvent;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class OrderAndStockNotificationListener {

    private final StockAlertNotificationUseCase stockAlertNotificationUseCase;

    public OrderAndStockNotificationListener(StockAlertNotificationUseCase stockAlertNotificationUseCase) {
        this.stockAlertNotificationUseCase = stockAlertNotificationUseCase;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onStockChanged(InventoryStockChangedEvent event) {
        stockAlertNotificationUseCase.synchronizeAlertsAsync();
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onOrderCreated(OrderPlacedEvent event) {
        stockAlertNotificationUseCase.synchronizeAlertsAsync();
    }
}
