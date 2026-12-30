package com.ecopizza.shared.settings.application.port.in;

import com.ecopizza.shared.settings.application.dto.DeliveryFeeConfigDTO;

import java.math.BigDecimal;

public interface StoreSettingsUseCase {

    BigDecimal getDeliveryFee();

    DeliveryFeeConfigDTO getDeliveryFeeConfig();

    DeliveryFeeConfigDTO updateDeliveryFee(BigDecimal rawFee);
}
