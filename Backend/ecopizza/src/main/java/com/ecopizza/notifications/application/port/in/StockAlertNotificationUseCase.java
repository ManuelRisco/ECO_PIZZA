package com.ecopizza.notifications.application.port.in;

import com.ecopizza.notifications.application.dto.StockAlertDTO;

import java.util.List;
import java.util.Map;

public interface StockAlertNotificationUseCase {

    void synchronizeAlertsAsync();

    void dispatchPendingAlertsAsync();

    int processPendingAlerts();

    int processPendingAlerts(boolean forceImmediate);

    Map<String, Object> getBatchNotificationStatus();

    List<StockAlertDTO> getRecentAlerts(Integer limit);

    List<Map<String, Object>> getRecentTriggerEvents(Integer limit);
}
