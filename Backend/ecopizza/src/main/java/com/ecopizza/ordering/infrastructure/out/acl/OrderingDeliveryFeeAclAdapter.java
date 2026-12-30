package com.ecopizza.ordering.infrastructure.out.acl;

import com.ecopizza.ordering.application.port.out.OrderingDeliveryFeePort;
import com.ecopizza.shared.settings.application.port.in.StoreSettingsUseCase;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class OrderingDeliveryFeeAclAdapter implements OrderingDeliveryFeePort {

    private final StoreSettingsUseCase storeSettingsUseCase;

    public OrderingDeliveryFeeAclAdapter(@Autowired(required = false) StoreSettingsUseCase storeSettingsUseCase) {
        this.storeSettingsUseCase = storeSettingsUseCase;
    }

    @Override
    public BigDecimal getDeliveryFee() {
        return storeSettingsUseCase != null ? storeSettingsUseCase.getDeliveryFee() : BigDecimal.ZERO;
    }
}
