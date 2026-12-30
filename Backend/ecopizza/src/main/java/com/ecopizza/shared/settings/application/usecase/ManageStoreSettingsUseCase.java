package com.ecopizza.shared.settings.application.usecase;

import com.ecopizza.shared.settings.application.dto.DeliveryFeeConfigDTO;
import com.ecopizza.shared.settings.application.port.in.StoreSettingsUseCase;
import com.ecopizza.shared.settings.application.port.out.StoreSettingsRepositoryPort;
import com.ecopizza.shared.settings.domain.model.DeliveryFeeSetting;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

public class ManageStoreSettingsUseCase implements StoreSettingsUseCase {

    private static final Logger log = LoggerFactory.getLogger(ManageStoreSettingsUseCase.class);

    private final StoreSettingsRepositoryPort settingsRepository;
    private volatile BigDecimal cachedDeliveryFee;
    private volatile LocalDateTime cachedUpdatedAt;

    public ManageStoreSettingsUseCase(StoreSettingsRepositoryPort settingsRepository) {
        this.settingsRepository = settingsRepository;
    }

    @Override
    public BigDecimal getDeliveryFee() {
        BigDecimal cached = this.cachedDeliveryFee;
        if (cached != null) {
            return cached;
        }
        return loadDeliveryFeeFromDb().deliveryFee();
    }

    @Override
    public DeliveryFeeConfigDTO getDeliveryFeeConfig() {
        BigDecimal cached = this.cachedDeliveryFee;
        if (cached != null) {
            return new DeliveryFeeConfigDTO(cached, DeliveryFeeSetting.CURRENCY_PEN, this.cachedUpdatedAt);
        }
        return loadDeliveryFeeFromDb();
    }

    @Override
    public synchronized DeliveryFeeConfigDTO updateDeliveryFee(BigDecimal rawFee) {
        BigDecimal normalized = DeliveryFeeSetting.normalizeAndValidate(rawFee);

        settingsRepository.upsertDeliveryFee(normalized);

        LocalDateTime now = LocalDateTime.now();
        this.cachedDeliveryFee = normalized;
        this.cachedUpdatedAt = now;
        log.info("Tarifa de delivery actualizada a S/ {}", normalized.toPlainString());
        return new DeliveryFeeConfigDTO(normalized, DeliveryFeeSetting.CURRENCY_PEN, now);
    }

    private DeliveryFeeConfigDTO loadDeliveryFeeFromDb() {
        try {
            Optional<DeliveryFeeConfigDTO> found = settingsRepository.findDeliveryFee();
            if (found.isPresent()) {
                DeliveryFeeConfigDTO cfg = found.get();
                this.cachedDeliveryFee = cfg.deliveryFee();
                this.cachedUpdatedAt = cfg.updatedAt();
                return cfg;
            }
        } catch (Exception e) {
            log.warn("No se pudo leer DELIVERY_FEE desde app_settings, usando valor por defecto S/ {}: {}",
                    DeliveryFeeSetting.DEFAULT_DELIVERY_FEE, e.getMessage());
        }
        this.cachedDeliveryFee = DeliveryFeeSetting.DEFAULT_DELIVERY_FEE;
        return new DeliveryFeeConfigDTO(DeliveryFeeSetting.DEFAULT_DELIVERY_FEE, DeliveryFeeSetting.CURRENCY_PEN, null);
    }
}
