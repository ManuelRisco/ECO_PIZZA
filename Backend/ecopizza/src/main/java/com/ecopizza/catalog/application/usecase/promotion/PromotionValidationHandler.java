package com.ecopizza.catalog.application.usecase.promotion;

import com.ecopizza.catalog.application.port.out.PromotionCustomerHistoryPort;
import com.ecopizza.catalog.domain.model.Promotion;
import com.ecopizza.catalog.domain.port.out.PromotionRepositoryPort;
import com.ecopizza.shared.domain.port.out.TransactionPort;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class PromotionValidationHandler {

    private static final String MSG_INVALID_CODE = "Código de promoción no válido";
    private static final String MSG_PROMO_NOT_AVAILABLE = "Esta promoción no está disponible actualmente";
    private static final String MSG_NEW_CUSTOMERS_ONLY = "Esta promoción es solo para nuevos clientes en su primera compra";
    private static final String MSG_MIN_PURCHASE = "Compra mínima requerida: S/ %.2f. Tu subtotal actual: S/ %.2f";
    private static final String KEY_VALID = "valid";
    private static final String KEY_MESSAGE = "message";

    private final PromotionRepositoryPort promotionRepository;
    private final PromotionCustomerHistoryPort customerHistoryPort;
    private final TransactionPort transactionPort;

    public PromotionValidationHandler(PromotionRepositoryPort promotionRepository,
                                      PromotionCustomerHistoryPort customerHistoryPort,
                                      TransactionPort transactionPort) {
        this.promotionRepository = promotionRepository;
        this.customerHistoryPort = customerHistoryPort;
        this.transactionPort = transactionPort;
    }

    public BigDecimal calcularDescuento(String code, BigDecimal orderTotal) {
        Promotion promotion = transactionPort.executeReadOnly(
                        () -> promotionRepository.findByCodeAndDeletedAtIsNull(code))
                .orElseThrow(() -> new IllegalArgumentException(MSG_INVALID_CODE));
        return calcularDescuento(promotion, orderTotal);
    }

    public BigDecimal calcularDescuento(Promotion promotion, BigDecimal orderTotal) {
        if (!promotion.canBeUsed()) {
            throw new IllegalArgumentException(MSG_PROMO_NOT_AVAILABLE);
        }
        if (promotion.getMinPurchase() != null && orderTotal.compareTo(promotion.getMinPurchase()) < 0) {
            throw new IllegalArgumentException(
                    String.format(MSG_MIN_PURCHASE, promotion.getMinPurchase(), orderTotal));
        }
        return promotion.calculateDiscount(orderTotal);
    }

    public void verificarReglasDeUsuario(Promotion promotion, Integer userId) {
        if (userId == null) {
            return;
        }
        if (promotion.isFirstPurchasePromotion()) {
            long orderCount = transactionPort.executeReadOnly(
                    () -> customerHistoryPort.countOrdersByUserId(userId));
            if (orderCount > 0) {
                throw new IllegalArgumentException(MSG_NEW_CUSTOMERS_ONLY);
            }
        }
    }

    public Map<String, Object> validarPromocionParaUsuario(String code, BigDecimal orderTotal, Integer userId) {
        return transactionPort.executeReadOnly(() -> {
            Map<String, Object> result = new HashMap<>();

            Optional<Promotion> promocionOpt = promotionRepository.findByCodeAndDeletedAtIsNull(code);
            if (promocionOpt.isEmpty()) {
                result.put(KEY_VALID, false);
                result.put(KEY_MESSAGE, MSG_INVALID_CODE);
                return result;
            }

            Promotion promotion = promocionOpt.get();
            if (!validateEligibility(promotion, orderTotal, userId, result)) {
                return result;
            }

            BigDecimal discount = promotion.calculateDiscount(orderTotal);
            BigDecimal finalTotal = orderTotal.subtract(discount);

            result.put(KEY_VALID, true);
            result.put("discount", discount);
            result.put("finalTotal", finalTotal);
            result.put(KEY_MESSAGE, String.format("Promoción aplicada: -S/ %.2f", discount));
            return result;
        });
    }

    public Map<String, Object> validarPromocionConItems(String code,
                                                        BigDecimal orderTotal,
                                                        Integer userId,
                                                        List<Map<String, Object>> items) {
        return transactionPort.executeReadOnly(() -> {
            Map<String, Object> result = new HashMap<>();

            Optional<Promotion> promocionOpt = promotionRepository.findByCodeAndDeletedAtIsNull(code);
            if (promocionOpt.isEmpty()) {
                result.put(KEY_VALID, false);
                result.put(KEY_MESSAGE, MSG_INVALID_CODE);
                return result;
            }

            Promotion promotion = promocionOpt.get();
            if (!validateEligibility(promotion, orderTotal, userId, result)) {
                return result;
            }

            BigDecimal discount = promotion.calculateDiscountForItems(items, orderTotal);
            if (discount.compareTo(BigDecimal.ZERO) == 0) {
                String applicableToText = switch (promotion.getApplicableTo()) {
                    case PIZZAS -> "pizzas";
                    case EXTRAS -> "extras (bebidas, postres, etc.)";
                    case SPECIFIC -> "productos específicos";
                    default -> "productos";
                };
                result.put(KEY_VALID, false);
                result.put(KEY_MESSAGE, String.format(
                        "Esta promoción solo aplica a %s. Agrega productos válidos para usar este código.",
                        applicableToText));
                return result;
            }

            BigDecimal finalTotal = orderTotal.subtract(discount);
            result.put(KEY_VALID, true);
            result.put("discount", discount);
            result.put("finalTotal", finalTotal);
            result.put(KEY_MESSAGE, String.format("Promoción aplicada: -S/ %.2f", discount));
            result.put("applicableTo", promotion.getApplicableTo().toString());
            return result;
        });
    }

    private boolean validateEligibility(Promotion promotion,
                                        BigDecimal orderTotal,
                                        Integer userId,
                                        Map<String, Object> result) {
        if (!promotion.canBeUsed()) {
            result.put(KEY_VALID, false);
            result.put(KEY_MESSAGE, MSG_PROMO_NOT_AVAILABLE);
            return false;
        }
        if (promotion.getMinPurchase() != null && orderTotal.compareTo(promotion.getMinPurchase()) < 0) {
            result.put(KEY_VALID, false);
            result.put(KEY_MESSAGE, String.format(MSG_MIN_PURCHASE, promotion.getMinPurchase(), orderTotal));
            result.put("minPurchase", promotion.getMinPurchase());
            result.put("currentTotal", orderTotal);
            return false;
        }
        if (promotion.isFirstPurchasePromotion() && userId != null && customerHistoryPort.countOrdersByUserId(userId) > 0) {
            result.put(KEY_VALID, false);
            result.put(KEY_MESSAGE, MSG_NEW_CUSTOMERS_ONLY);
            return false;
        }
        return true;
    }
}
