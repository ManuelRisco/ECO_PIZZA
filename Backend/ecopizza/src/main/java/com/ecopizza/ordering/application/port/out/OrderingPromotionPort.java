package com.ecopizza.ordering.application.port.out;

import java.math.BigDecimal;
import java.util.Optional;

public interface OrderingPromotionPort {

    record AppliedPromotionSnapshot(Integer id, String code, BigDecimal discount) {}

    Optional<AppliedPromotionSnapshot> previewDiscount(String promoCode, BigDecimal subtotal);

    BigDecimal applyUserValidatedDiscount(String promoCode, Integer userId, BigDecimal subtotal);

    Optional<AppliedPromotionSnapshot> tryApplyForDirectOrder(String promoCode, Integer userId, BigDecimal subtotal);

    void incrementUsageSafely(String promoCode);
}
