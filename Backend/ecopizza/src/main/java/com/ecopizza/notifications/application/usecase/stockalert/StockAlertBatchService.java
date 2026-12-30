package com.ecopizza.notifications.application.usecase.stockalert;

import com.ecopizza.notifications.application.dto.StockAlertDTO;
import com.ecopizza.notifications.application.port.in.OrderNotificationUseCase;
import com.ecopizza.notifications.application.port.in.StockAlertNotificationUseCase;
import com.ecopizza.notifications.application.port.out.StockAlertStorePort;
import com.ecopizza.shared.domain.port.out.AsyncTaskPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;

public class StockAlertBatchService implements StockAlertNotificationUseCase {

    private static final Logger log = LoggerFactory.getLogger(StockAlertBatchService.class);

    private final StockAlertStorePort stockAlertStore;
    private final OrderNotificationUseCase orderNotificationUseCase;
    private final AsyncTaskPort asyncTaskPort;
    private final int batchWindowSeconds;
    private final ReentrantLock dispatchLock = new ReentrantLock();

    private volatile long backoffUntilEpochMs = 0L;

    public StockAlertBatchService(StockAlertStorePort stockAlertStore,
                                  OrderNotificationUseCase orderNotificationUseCase,
                                  AsyncTaskPort asyncTaskPort,
                                  int batchWindowSeconds) {
        this.stockAlertStore = stockAlertStore;
        this.orderNotificationUseCase = orderNotificationUseCase;
        this.asyncTaskPort = asyncTaskPort;
        this.batchWindowSeconds = batchWindowSeconds;
    }

    @Override
    public void synchronizeAlertsAsync() {
        asyncTaskPort.executeAsync(() -> {
            if (!stockAlertStore.isAvailable()) {
                return;
            }
            try {
                stockAlertStore.synchronizeWithLiveCatalog();
            } catch (Exception ex) {
                log.debug("Sincronizaci\u00f3n de alertas omitida: {}", ex.getMessage());
            }
        });
    }

    @Override
    public void dispatchPendingAlertsAsync() {
        asyncTaskPort.executeAsync(() -> processPendingAlerts(false));
    }

    @Override
    public int processPendingAlerts() {
        return processPendingAlerts(false);
    }

    @Override
    public int processPendingAlerts(boolean forceImmediate) {
        if (!forceImmediate && System.currentTimeMillis() < backoffUntilEpochMs) {
            return 0;
        }
        if (!stockAlertStore.isAvailable()) {
            return 0;
        }
        if (!dispatchLock.tryLock()) {
            return 0;
        }

        try {
            stockAlertStore.synchronizeWithLiveCatalog();

            if (!orderNotificationUseCase.isMailOperational()) {
                return 0;
            }

            if (!forceImmediate && batchWindowSeconds > 0) {
                Integer oldestAgeSec = stockAlertStore.findOldestPendingAgeSeconds();
                if (oldestAgeSec == null || oldestAgeSec < batchWindowSeconds) {
                    return 0;
                }
            }

            List<StockAlertDTO> rawPending = stockAlertStore.findPendingAlerts(200);
            if (rawPending.isEmpty()) {
                return 0;
            }

            Map<String, StockAlertDTO> uniqueByItem = new LinkedHashMap<>();
            List<Integer> allIdsToMark = new ArrayList<>();
            for (StockAlertDTO dto : rawPending) {
                allIdsToMark.add(dto.getId());
                String key = (dto.getItemType() != null ? dto.getItemType().toUpperCase() : "") + ":" + dto.getItemId();
                uniqueByItem.putIfAbsent(key, dto);
            }

            List<StockAlertDTO> consolidatedAlerts = new ArrayList<>(uniqueByItem.values());

            try {
                List<String> recipients = orderNotificationUseCase.sendStockShortageAlertEmail(consolidatedAlerts);
                if (!recipients.isEmpty()) {
                    backoffUntilEpochMs = 0L;
                    stockAlertStore.markAlertsSent(allIdsToMark, String.join(", ", recipients));
                    return consolidatedAlerts.size();
                }
            } catch (Exception mailEx) {
                backoffUntilEpochMs = System.currentTimeMillis() + 60_000L;
                log.warn("No se pudo despachar correo consolidado de alerta de stock (reintento en 60s): {}", mailEx.getMessage());
                String errMsg = mailEx.getMessage() != null
                        ? mailEx.getMessage().substring(0, Math.min(480, mailEx.getMessage().length()))
                        : "Error SMTP desconocido";
                stockAlertStore.markAlertsFailed(allIdsToMark, errMsg);
            }
            return 0;
        } catch (Exception ex) {
            log.debug("Consulta de stock_alerts omitida o con aviso: {}", ex.getMessage());
            return 0;
        } finally {
            dispatchLock.unlock();
        }
    }

    @Override
    public Map<String, Object> getBatchNotificationStatus() {
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("mailOperational", orderNotificationUseCase.isMailOperational());
        status.put("batchWindowSeconds", batchWindowSeconds);

        if (!stockAlertStore.isAvailable()) {
            status.put("pendingBatchCount", 0);
            status.put("secondsRemaining", 0);
            status.put("notifiedActiveCount", 0);
            status.put("lastSentAt", null);
            status.put("lastRecipients", null);
            status.put("activeAlerts", List.of());
            return status;
        }

        try {
            stockAlertStore.synchronizeWithLiveCatalog();
            List<StockAlertDTO> activeAlerts = stockAlertStore.findActiveAlerts();

            long pendingCount = activeAlerts.stream().filter(a -> !a.isEmailSent()).count();
            long notifiedActiveCount = activeAlerts.stream().filter(StockAlertDTO::isEmailSent).count();

            int secondsRemaining = 0;
            if (pendingCount > 0 && batchWindowSeconds > 0) {
                Integer oldestAgeSec = stockAlertStore.findOldestPendingAgeSeconds();
                int age = oldestAgeSec != null ? Math.max(0, oldestAgeSec) : 0;
                secondsRemaining = Math.max(0, batchWindowSeconds - age);
            }

            Map<String, Object> lastSentInfo = stockAlertStore.findLastSentInfo();

            status.put("pendingBatchCount", pendingCount);
            status.put("secondsRemaining", secondsRemaining);
            status.put("notifiedActiveCount", notifiedActiveCount);
            status.put("lastSentAt", lastSentInfo != null ? lastSentInfo.get("lastSentAt") : null);
            status.put("lastRecipients", lastSentInfo != null ? lastSentInfo.get("lastRecipients") : null);
            status.put("activeAlerts", activeAlerts);
        } catch (Exception ex) {
            log.debug("No se pudo obtener estado de lote de alertas: {}", ex.getMessage());
            status.put("pendingBatchCount", 0);
            status.put("secondsRemaining", 0);
            status.put("notifiedActiveCount", 0);
            status.put("activeAlerts", List.of());
        }
        return status;
    }

    @Override
    public List<StockAlertDTO> getRecentAlerts(Integer limit) {
        if (!stockAlertStore.isAvailable()) {
            return List.of();
        }
        int safeLimit = (limit != null && limit > 0) ? Math.min(limit, 200) : 50;
        return stockAlertStore.findRecentAlerts(safeLimit);
    }

    @Override
    public List<Map<String, Object>> getRecentTriggerEvents(Integer limit) {
        if (!stockAlertStore.isAvailable()) {
            return List.of();
        }
        int safeLimit = (limit != null && limit > 0) ? Math.min(limit, 200) : 50;
        return stockAlertStore.findRecentTriggerEvents(safeLimit);
    }
}
