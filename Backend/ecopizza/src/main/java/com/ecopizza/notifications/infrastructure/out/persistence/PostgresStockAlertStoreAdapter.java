package com.ecopizza.notifications.infrastructure.out.persistence;

import com.ecopizza.notifications.application.dto.StockAlertDTO;
import com.ecopizza.notifications.application.port.out.StockAlertStorePort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class PostgresStockAlertStoreAdapter implements StockAlertStorePort {

    private final JdbcTemplate jdbcTemplate;
    private final DataSource dataSource;
    private volatile Boolean postgresSupported;

    public PostgresStockAlertStoreAdapter(JdbcTemplate jdbcTemplate, DataSource dataSource) {
        this.jdbcTemplate = jdbcTemplate;
        this.dataSource = dataSource;
    }

    @Override
    public boolean isAvailable() {
        Boolean cached = this.postgresSupported;
        if (cached != null) {
            return cached;
        }
        try (Connection conn = dataSource.getConnection()) {
            String product = conn.getMetaData().getDatabaseProductName();
            boolean isPg = product != null && product.toLowerCase(Locale.ROOT).contains("postgresql");
            if (!isPg) {
                this.postgresSupported = false;
                return false;
            }
            Integer exists = jdbcTemplate.queryForObject(
                    "SELECT CASE WHEN to_regclass('public.stock_alerts') IS NOT NULL THEN 1 ELSE 0 END",
                    Integer.class);
            boolean ready = exists != null && exists == 1;
            if (ready) {
                this.postgresSupported = true;
            }
            return ready;
        } catch (Exception ex) {
            return false;
        }
    }

    @Override
    public void synchronizeWithLiveCatalog() {
        resolveHealthyOrDeletedAlerts();
        refreshPendingAlertMetrics();
        insertMissingLowStockAlerts();
    }

    private void resolveHealthyOrDeletedAlerts() {
        jdbcTemplate.update("""
            UPDATE stock_alerts sa
            SET isResolved = TRUE,
                resolvedAt = CURRENT_TIMESTAMP,
                resolvedByStock = COALESCE((
                    SELECT CAST(ing.stockQuantity AS NUMERIC(12,2))
                    FROM ingredients ing
                    WHERE ing.id = sa.itemId
                ), sa.newStock),
                emailError = CASE
                    WHEN sa.emailSent = FALSE THEN 'Stock repuesto sobre el mínimo antes del envío del lote'
                    ELSE sa.emailError
                END
            WHERE sa.isResolved = FALSE
              AND sa.itemType = 'INGREDIENT'
              AND (
                  NOT EXISTS (SELECT 1 FROM ingredients ing WHERE ing.id = sa.itemId)
                  OR EXISTS (
                      SELECT 1 FROM ingredients ing
                      WHERE ing.id = sa.itemId
                        AND (
                            ing.deletedAt IS NOT NULL
                            OR (CAST(ing.stockQuantity AS NUMERIC(12,2)) > COALESCE(CAST(ing.minStock AS NUMERIC(12,2)), 0.00)
                                AND CAST(ing.stockQuantity AS NUMERIC(12,2)) > 0)
                        )
                  )
              )
            """);

        jdbcTemplate.update("""
            UPDATE stock_alerts sa
            SET isResolved = TRUE,
                resolvedAt = CURRENT_TIMESTAMP,
                resolvedByStock = COALESCE((
                    SELECT CAST(ext.stockQuantity AS NUMERIC(12,2))
                    FROM extras ext
                    WHERE ext.id = sa.itemId
                ), sa.newStock),
                emailError = CASE
                    WHEN sa.emailSent = FALSE THEN 'Stock repuesto sobre el mínimo antes del envío del lote'
                    ELSE sa.emailError
                END
            WHERE sa.isResolved = FALSE
              AND sa.itemType = 'EXTRA'
              AND (
                  NOT EXISTS (SELECT 1 FROM extras ext WHERE ext.id = sa.itemId)
                  OR EXISTS (
                      SELECT 1 FROM extras ext
                      WHERE ext.id = sa.itemId
                        AND (
                            ext.deletedAt IS NOT NULL
                            OR (ext.stockQuantity > COALESCE(ext.minStock, 5) AND ext.stockQuantity > 0)
                        )
                  )
              )
            """);

        jdbcTemplate.update("""
            UPDATE stock_alerts sa
            SET isResolved = TRUE,
                resolvedAt = CURRENT_TIMESTAMP,
                resolvedByStock = COALESCE((
                    SELECT CAST(sz.stockQuantity AS NUMERIC(12,2))
                    FROM sizes sz
                    WHERE sz.id = sa.itemId
                ), sa.newStock),
                emailError = CASE
                    WHEN sa.emailSent = FALSE THEN 'Stock repuesto sobre el mínimo antes del envío del lote'
                    ELSE sa.emailError
                END
            WHERE sa.isResolved = FALSE
              AND sa.itemType = 'SIZE'
              AND (
                  NOT EXISTS (SELECT 1 FROM sizes sz WHERE sz.id = sa.itemId)
                  OR EXISTS (
                      SELECT 1 FROM sizes sz
                      WHERE sz.id = sa.itemId
                        AND (
                            sz.deletedAt IS NOT NULL
                            OR (sz.stockQuantity > COALESCE(sz.minStock, 10) AND sz.stockQuantity > 0)
                        )
                  )
              )
            """);
    }

    private void refreshPendingAlertMetrics() {
        jdbcTemplate.update("""
            UPDATE stock_alerts sa
            SET newStock = CAST(ing.stockQuantity AS NUMERIC(12,2)),
                minStock = COALESCE(CAST(ing.minStock AS NUMERIC(12,2)), 0.00),
                deficitAmount = CASE
                    WHEN COALESCE(CAST(ing.minStock AS NUMERIC(12,2)), 0.00) > CAST(ing.stockQuantity AS NUMERIC(12,2))
                        THEN COALESCE(CAST(ing.minStock AS NUMERIC(12,2)), 0.00) - CAST(ing.stockQuantity AS NUMERIC(12,2))
                    ELSE 0.00
                END,
                alertLevel = CASE WHEN CAST(ing.stockQuantity AS NUMERIC(12,2)) <= 0 THEN 'OUT_OF_STOCK' ELSE 'LOW_STOCK' END
            FROM ingredients ing
            WHERE sa.itemId = ing.id
              AND sa.isResolved = FALSE
              AND sa.emailSent = FALSE
              AND sa.itemType = 'INGREDIENT'
            """);

        jdbcTemplate.update("""
            UPDATE stock_alerts sa
            SET newStock = CAST(ext.stockQuantity AS NUMERIC(12,2)),
                minStock = CAST(COALESCE(ext.minStock, 5) AS NUMERIC(12,2)),
                deficitAmount = CASE
                    WHEN COALESCE(ext.minStock, 5) > ext.stockQuantity
                        THEN CAST(COALESCE(ext.minStock, 5) - ext.stockQuantity AS NUMERIC(12,2))
                    ELSE 0.00
                END,
                alertLevel = CASE WHEN ext.stockQuantity <= 0 THEN 'OUT_OF_STOCK' ELSE 'LOW_STOCK' END
            FROM extras ext
            WHERE sa.itemId = ext.id
              AND sa.isResolved = FALSE
              AND sa.emailSent = FALSE
              AND sa.itemType = 'EXTRA'
            """);

        jdbcTemplate.update("""
            UPDATE stock_alerts sa
            SET newStock = CAST(sz.stockQuantity AS NUMERIC(12,2)),
                minStock = CAST(COALESCE(sz.minStock, 10) AS NUMERIC(12,2)),
                deficitAmount = CASE
                    WHEN COALESCE(sz.minStock, 10) > sz.stockQuantity
                        THEN CAST(COALESCE(sz.minStock, 10) - sz.stockQuantity AS NUMERIC(12,2))
                    ELSE 0.00
                END,
                alertLevel = CASE WHEN sz.stockQuantity <= 0 THEN 'OUT_OF_STOCK' ELSE 'LOW_STOCK' END
            FROM sizes sz
            WHERE sa.itemId = sz.id
              AND sa.isResolved = FALSE
              AND sa.emailSent = FALSE
              AND sa.itemType = 'SIZE'
            """);
    }

    private void insertMissingLowStockAlerts() {
        jdbcTemplate.update("""
            INSERT INTO stock_alerts (
                itemType, itemId, itemName, unit,
                movementDirection, movementType,
                previousStock, movementQuantity, newStock, minStock, deficitAmount,
                alertLevel, reason
            )
            SELECT
                'INGREDIENT',
                ing.id,
                ing.name,
                COALESCE(ing.unit, 'g'),
                'SALIDA',
                'CATALOG_SYNC',
                CAST(ing.stockQuantity AS NUMERIC(12,2)),
                0.00,
                CAST(ing.stockQuantity AS NUMERIC(12,2)),
                COALESCE(CAST(ing.minStock AS NUMERIC(12,2)), 0.00),
                CASE
                    WHEN COALESCE(CAST(ing.minStock AS NUMERIC(12,2)), 0.00) > CAST(ing.stockQuantity AS NUMERIC(12,2))
                        THEN COALESCE(CAST(ing.minStock AS NUMERIC(12,2)), 0.00) - CAST(ing.stockQuantity AS NUMERIC(12,2))
                    ELSE 0.00
                END,
                CASE WHEN CAST(ing.stockQuantity AS NUMERIC(12,2)) <= 0 THEN 'OUT_OF_STOCK' ELSE 'LOW_STOCK' END,
                'Stock actual en o debajo del mínimo configurado'
            FROM ingredients ing
            WHERE ing.deletedAt IS NULL
              AND (CAST(ing.stockQuantity AS NUMERIC(12,2)) <= 0
                   OR CAST(ing.stockQuantity AS NUMERIC(12,2)) <= COALESCE(CAST(ing.minStock AS NUMERIC(12,2)), 0.00))
              AND NOT EXISTS (
                  SELECT 1 FROM stock_alerts sa
                  WHERE sa.itemType = 'INGREDIENT' AND sa.itemId = ing.id AND sa.isResolved = FALSE
              )
            """);

        jdbcTemplate.update("""
            INSERT INTO stock_alerts (
                itemType, itemId, itemName, unit,
                movementDirection, movementType,
                previousStock, movementQuantity, newStock, minStock, deficitAmount,
                alertLevel, reason
            )
            SELECT
                'EXTRA',
                ext.id,
                ext.name,
                'und',
                'SALIDA',
                'CATALOG_SYNC',
                CAST(ext.stockQuantity AS NUMERIC(12,2)),
                0.00,
                CAST(ext.stockQuantity AS NUMERIC(12,2)),
                CAST(COALESCE(ext.minStock, 5) AS NUMERIC(12,2)),
                CASE
                    WHEN COALESCE(ext.minStock, 5) > ext.stockQuantity
                        THEN CAST(COALESCE(ext.minStock, 5) - ext.stockQuantity AS NUMERIC(12,2))
                    ELSE 0.00
                END,
                CASE WHEN ext.stockQuantity <= 0 THEN 'OUT_OF_STOCK' ELSE 'LOW_STOCK' END,
                'Stock actual en o debajo del mínimo configurado'
            FROM extras ext
            WHERE ext.deletedAt IS NULL
              AND (ext.stockQuantity <= 0 OR ext.stockQuantity <= COALESCE(ext.minStock, 5))
              AND NOT EXISTS (
                  SELECT 1 FROM stock_alerts sa
                  WHERE sa.itemType = 'EXTRA' AND sa.itemId = ext.id AND sa.isResolved = FALSE
              )
            """);

        jdbcTemplate.update("""
            INSERT INTO stock_alerts (
                itemType, itemId, itemName, unit,
                movementDirection, movementType,
                previousStock, movementQuantity, newStock, minStock, deficitAmount,
                alertLevel, reason
            )
            SELECT
                'SIZE',
                sz.id,
                CONCAT('Masa ', sz.name),
                'und',
                'SALIDA',
                'CATALOG_SYNC',
                CAST(sz.stockQuantity AS NUMERIC(12,2)),
                0.00,
                CAST(sz.stockQuantity AS NUMERIC(12,2)),
                CAST(COALESCE(sz.minStock, 10) AS NUMERIC(12,2)),
                CASE
                    WHEN COALESCE(sz.minStock, 10) > sz.stockQuantity
                        THEN CAST(COALESCE(sz.minStock, 10) - sz.stockQuantity AS NUMERIC(12,2))
                    ELSE 0.00
                END,
                CASE WHEN sz.stockQuantity <= 0 THEN 'OUT_OF_STOCK' ELSE 'LOW_STOCK' END,
                'Stock actual en o debajo del mínimo configurado'
            FROM sizes sz
            WHERE sz.deletedAt IS NULL
              AND (sz.stockQuantity <= 0 OR sz.stockQuantity <= COALESCE(sz.minStock, 10))
              AND NOT EXISTS (
                  SELECT 1 FROM stock_alerts sa
                  WHERE sa.itemType = 'SIZE' AND sa.itemId = sz.id AND sa.isResolved = FALSE
              )
            """);
    }

    @Override
    public Integer findOldestPendingAgeSeconds() {
        return jdbcTemplate.queryForObject(
                "SELECT CAST(EXTRACT(EPOCH FROM (CURRENT_TIMESTAMP - MIN(createdAt))) AS INTEGER) FROM stock_alerts WHERE emailSent = FALSE AND isResolved = FALSE",
                Integer.class);
    }

    @Override
    public List<StockAlertDTO> findPendingAlerts(int limit) {
        String selectSql = """
            SELECT
                id, itemType, itemId, itemName, unit,
                movementDirection, movementType,
                previousStock, movementQuantity, newStock, minStock, deficitAmount,
                alertLevel, referenceType, referenceId, reason,
                isResolved, emailSent, emailRecipients, emailError,
                createdAt, sentAt, resolvedAt, resolvedByStock
            FROM stock_alerts
            WHERE emailSent = FALSE AND isResolved = FALSE
            ORDER BY CASE WHEN alertLevel = 'OUT_OF_STOCK' THEN 0 ELSE 1 END, createdAt ASC, id ASC
            LIMIT ?
            """;
        return jdbcTemplate.query(selectSql, (rs, rowNum) -> mapStockAlert(rs), limit);
    }

    @Override
    public void markAlertsSent(List<Integer> alertIds, String recipientsCsv) {
        String placeholders = alertIds.stream().map(id -> "?").collect(Collectors.joining(","));
        String updateSql = "UPDATE stock_alerts SET emailSent = TRUE, sentAt = CURRENT_TIMESTAMP, emailRecipients = ?, emailError = NULL WHERE id IN (" + placeholders + ")";
        Object[] params = new Object[alertIds.size() + 1];
        params[0] = recipientsCsv;
        for (int i = 0; i < alertIds.size(); i++) {
            params[i + 1] = alertIds.get(i);
        }
        jdbcTemplate.update(updateSql, params);
    }

    @Override
    public void markAlertsFailed(List<Integer> alertIds, String errorMessage) {
        String placeholders = alertIds.stream().map(id -> "?").collect(Collectors.joining(","));
        String errSql = "UPDATE stock_alerts SET emailError = ? WHERE id IN (" + placeholders + ")";
        Object[] params = new Object[alertIds.size() + 1];
        params[0] = errorMessage;
        for (int i = 0; i < alertIds.size(); i++) {
            params[i + 1] = alertIds.get(i);
        }
        jdbcTemplate.update(errSql, params);
    }

    @Override
    public List<StockAlertDTO> findActiveAlerts() {
        String activeSql = """
            SELECT
                id, itemType, itemId, itemName, unit,
                movementDirection, movementType,
                previousStock, movementQuantity, newStock, minStock, deficitAmount,
                alertLevel, referenceType, referenceId, reason,
                isResolved, emailSent, emailRecipients, emailError,
                createdAt, sentAt, resolvedAt, resolvedByStock
            FROM stock_alerts
            WHERE isResolved = FALSE
            ORDER BY emailSent ASC, createdAt ASC
            """;
        return jdbcTemplate.query(activeSql, (rs, rowNum) -> mapStockAlert(rs));
    }

    @Override
    public Map<String, Object> findLastSentInfo() {
        return jdbcTemplate.query(
                "SELECT sentAt, emailRecipients FROM stock_alerts WHERE emailSent = TRUE AND sentAt IS NOT NULL ORDER BY sentAt DESC LIMIT 1",
                rs -> {
                    Map<String, Object> info = new LinkedHashMap<>();
                    if (rs.next()) {
                        Timestamp ts = rs.getTimestamp("sentAt");
                        info.put("lastSentAt", ts != null ? ts.toLocalDateTime() : null);
                        info.put("lastRecipients", rs.getString("emailRecipients"));
                    }
                    return info;
                });
    }

    @Override
    public List<StockAlertDTO> findRecentAlerts(int limit) {
        String sql = """
            SELECT
                id, itemType, itemId, itemName, unit,
                movementDirection, movementType,
                previousStock, movementQuantity, newStock, minStock, deficitAmount,
                alertLevel, referenceType, referenceId, reason,
                isResolved, emailSent, emailRecipients, emailError,
                createdAt, sentAt, resolvedAt, resolvedByStock
            FROM stock_alerts
            ORDER BY createdAt DESC
            LIMIT ?
            """;
        return jdbcTemplate.query(sql, (rs, rowNum) -> mapStockAlert(rs), limit);
    }

    @Override
    public List<Map<String, Object>> findRecentTriggerEvents(int limit) {
        String sql = """
            SELECT
                id, itemType, itemId, itemName, unit, direction, movementType,
                previousStock, deltaQuantity, newStock, minStock, stockStatus,
                referenceType, referenceId, reason, createdAt
            FROM stock_trigger_events
            ORDER BY createdAt DESC
            LIMIT ?
            """;
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", rs.getLong("id"));
            row.put("itemType", rs.getString("itemType"));
            row.put("itemId", rs.getInt("itemId"));
            row.put("itemName", rs.getString("itemName"));
            row.put("unit", rs.getString("unit"));
            row.put("direction", rs.getString("direction"));
            row.put("movementType", rs.getString("movementType"));
            row.put("previousStock", rs.getBigDecimal("previousStock"));
            row.put("deltaQuantity", rs.getBigDecimal("deltaQuantity"));
            row.put("newStock", rs.getBigDecimal("newStock"));
            row.put("minStock", rs.getBigDecimal("minStock"));
            row.put("stockStatus", rs.getString("stockStatus"));
            row.put("referenceType", rs.getString("referenceType"));
            row.put("referenceId", rs.getObject("referenceId"));
            row.put("reason", rs.getString("reason"));
            Timestamp created = rs.getTimestamp("createdAt");
            row.put("createdAt", created != null ? created.toLocalDateTime() : null);
            return row;
        }, limit);
    }

    private StockAlertDTO mapStockAlert(ResultSet rs) throws SQLException {
        StockAlertDTO dto = new StockAlertDTO();
        dto.setId(rs.getInt("id"));
        dto.setItemType(rs.getString("itemType"));
        dto.setItemId(rs.getInt("itemId"));
        dto.setItemName(rs.getString("itemName"));
        dto.setUnit(rs.getString("unit"));
        dto.setMovementDirection(rs.getString("movementDirection"));
        dto.setMovementType(rs.getString("movementType"));
        dto.setPreviousStock(rs.getBigDecimal("previousStock"));
        dto.setMovementQuantity(rs.getBigDecimal("movementQuantity"));
        dto.setNewStock(rs.getBigDecimal("newStock"));
        dto.setMinStock(rs.getBigDecimal("minStock"));
        dto.setDeficitAmount(rs.getBigDecimal("deficitAmount"));
        dto.setAlertLevel(rs.getString("alertLevel"));
        dto.setReferenceType(rs.getString("referenceType"));
        dto.setReferenceId(rs.getObject("referenceId") != null ? rs.getInt("referenceId") : null);
        dto.setReason(rs.getString("reason"));
        dto.setResolved(rs.getBoolean("isResolved"));
        dto.setEmailSent(rs.getBoolean("emailSent"));
        dto.setEmailRecipients(rs.getString("emailRecipients"));
        dto.setEmailError(rs.getString("emailError"));
        Timestamp created = rs.getTimestamp("createdAt");
        dto.setCreatedAt(created != null ? created.toLocalDateTime() : null);
        Timestamp sent = rs.getTimestamp("sentAt");
        dto.setSentAt(sent != null ? sent.toLocalDateTime() : null);
        Timestamp resolved = rs.getTimestamp("resolvedAt");
        dto.setResolvedAt(resolved != null ? resolved.toLocalDateTime() : null);
        dto.setResolvedByStock(rs.getBigDecimal("resolvedByStock"));
        return dto;
    }
}
