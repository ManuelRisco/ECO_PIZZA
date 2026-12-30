package com.ecopizza.shared.settings.infrastructure.out.persistence;

import com.ecopizza.shared.settings.application.dto.DeliveryFeeConfigDTO;
import com.ecopizza.shared.settings.application.port.out.StoreSettingsRepositoryPort;
import com.ecopizza.shared.settings.domain.model.DeliveryFeeSetting;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Component
public class JdbcStoreSettingsAdapter implements StoreSettingsRepositoryPort {

    private final JdbcTemplate jdbcTemplate;

    public JdbcStoreSettingsAdapter(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Optional<DeliveryFeeConfigDTO> findDeliveryFee() {
        List<DeliveryFeeConfigDTO> rows = jdbcTemplate.query(
                "SELECT setting_value, updated_at FROM app_settings WHERE setting_key = ?",
                (rs, rowNum) -> {
                    String rawVal = rs.getString("setting_value");
                    Timestamp ts = rs.getTimestamp("updated_at");
                    BigDecimal parsed = DeliveryFeeSetting.parseOrDefault(rawVal);
                    LocalDateTime updatedAt = ts != null ? ts.toLocalDateTime() : null;
                    return new DeliveryFeeConfigDTO(parsed, DeliveryFeeSetting.CURRENCY_PEN, updatedAt);
                },
                DeliveryFeeSetting.KEY_DELIVERY_FEE
        );
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    @Override
    public void upsertDeliveryFee(BigDecimal normalizedFee) {
        int updated = jdbcTemplate.update(
                "UPDATE app_settings SET setting_value = ?, updated_at = CURRENT_TIMESTAMP WHERE setting_key = ?",
                normalizedFee.toPlainString(),
                DeliveryFeeSetting.KEY_DELIVERY_FEE
        );
        if (updated == 0) {
            jdbcTemplate.update(
                    "INSERT INTO app_settings (setting_key, setting_value, description, updated_at) VALUES (?, ?, ?, CURRENT_TIMESTAMP)",
                    DeliveryFeeSetting.KEY_DELIVERY_FEE,
                    normalizedFee.toPlainString(),
                    "Tarifa estandar de envio a domicilio (PEN)"
            );
        }
    }
}
