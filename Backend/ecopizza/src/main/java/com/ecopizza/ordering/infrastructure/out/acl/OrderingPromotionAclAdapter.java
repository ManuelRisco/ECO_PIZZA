package com.ecopizza.ordering.infrastructure.out.acl;

import com.ecopizza.catalog.application.port.in.PromotionManagementUseCase;
import com.ecopizza.catalog.domain.model.Promotion;
import com.ecopizza.ordering.application.port.out.OrderingPromotionPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Optional;

@Component
public class OrderingPromotionAclAdapter implements OrderingPromotionPort {

    private static final Logger logger = LoggerFactory.getLogger(OrderingPromotionAclAdapter.class);

    private final PromotionManagementUseCase promotionUseCase;

    public OrderingPromotionAclAdapter(PromotionManagementUseCase promotionUseCase) {
        this.promotionUseCase = promotionUseCase;
    }

    @Override
    public Optional<AppliedPromotionSnapshot> previewDiscount(String promoCode, BigDecimal subtotal) {
        if (promoCode == null || promoCode.trim().isEmpty()) {
            return Optional.empty();
        }
        return promotionUseCase.obtenerPorCodigo(promoCode).map(promo -> {
            BigDecimal discount = promotionUseCase.calcularDescuento(promo, subtotal);
            return new AppliedPromotionSnapshot(promo.getId(), promo.getCode(), discount);
        });
    }

    @Override
    public BigDecimal applyUserValidatedDiscount(String promoCode, Integer userId, BigDecimal subtotal) {
        if (promoCode == null || promoCode.trim().isEmpty()) {
            return BigDecimal.ZERO;
        }
        Promotion promo = promotionUseCase.obtenerPorCodigo(promoCode).orElse(null);
        if (promo == null) {
            return BigDecimal.ZERO;
        }
        promotionUseCase.verificarReglasDeUsuario(promo, userId);
        return promotionUseCase.calcularDescuento(promo, subtotal);
    }

    @Override
    public Optional<AppliedPromotionSnapshot> tryApplyForDirectOrder(String promoCode, Integer userId, BigDecimal subtotal) {
        if (promoCode == null || promoCode.trim().isEmpty()) {
            return Optional.empty();
        }
        try {
            Optional<Promotion> opt = promotionUseCase.obtenerPorCodigo(promoCode);
            if (opt.isPresent()) {
                Promotion promotion = opt.get();
                promotionUseCase.verificarReglasDeUsuario(promotion, userId);
                BigDecimal discount = promotionUseCase.calcularDescuento(promotion, subtotal);
                return Optional.of(new AppliedPromotionSnapshot(promotion.getId(), promotion.getCode(), discount));
            }
        } catch (IllegalArgumentException ignored) {
        }
        return Optional.empty();
    }

    @Override
    public void incrementUsageSafely(String promoCode) {
        if (promoCode == null || promoCode.isBlank()) {
            return;
        }
        try {
            promotionUseCase.incrementarUsoPromocion(promoCode);
        } catch (Exception ex) {
            logger.error("Error al incrementar uso de promoci\u00f3n", ex);
        }
    }
}
