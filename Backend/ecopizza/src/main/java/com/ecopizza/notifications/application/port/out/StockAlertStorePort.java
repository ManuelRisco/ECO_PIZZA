package com.ecopizza.notifications.application.port.out;

import com.ecopizza.notifications.application.dto.StockAlertDTO;

import java.util.List;
import java.util.Map;

public interface StockAlertStorePort {

    boolean isAvailable();

    void synchronizeWithLiveCatalog();

    Integer findOldestPendingAgeSeconds();

    List<StockAlertDTO> findPendingAlerts(int limit);

    void markAlertsSent(List<Integer> alertIds, String recipientsCsv);

    void markAlertsFailed(List<Integer> alertIds, String errorMessage);

    List<StockAlertDTO> findActiveAlerts();

    Map<String, Object> findLastSentInfo();

    List<StockAlertDTO> findRecentAlerts(int limit);

    List<Map<String, Object>> findRecentTriggerEvents(int limit);
}
