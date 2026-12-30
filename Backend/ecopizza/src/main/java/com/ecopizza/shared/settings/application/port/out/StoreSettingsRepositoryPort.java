package com.ecopizza.shared.settings.application.port.out;

import com.ecopizza.shared.settings.application.dto.DeliveryFeeConfigDTO;

import java.math.BigDecimal;
import java.util.Optional;

public interface StoreSettingsRepositoryPort {

    Optional<DeliveryFeeConfigDTO> findDeliveryFee();

    void upsertDeliveryFee(BigDecimal normalizedFee);
}
