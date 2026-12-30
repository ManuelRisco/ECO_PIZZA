package com.ecopizza.ordering.application.port.out;

import java.math.BigDecimal;

public interface OrderingDeliveryFeePort {

    BigDecimal getDeliveryFee();
}
