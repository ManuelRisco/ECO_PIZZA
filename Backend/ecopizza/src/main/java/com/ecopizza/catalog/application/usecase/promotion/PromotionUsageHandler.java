package com.ecopizza.catalog.application.usecase.promotion;

import com.ecopizza.catalog.domain.model.Promotion;
import com.ecopizza.catalog.domain.port.out.PromotionRepositoryPort;
import com.ecopizza.shared.domain.port.out.CachePort;
import com.ecopizza.shared.domain.port.out.TransactionPort;

import java.util.List;
import java.util.Optional;

public class PromotionUsageHandler {

    private static final List<String> PROMO_CACHES = List.of("allPromotions", "activePromotions", "promotionsByType");

    private final PromotionRepositoryPort promotionRepository;
    private final TransactionPort transactionPort;
    private final CachePort cachePort;

    public PromotionUsageHandler(PromotionRepositoryPort promotionRepository,
                                 TransactionPort transactionPort,
                                 CachePort cachePort) {
        this.promotionRepository = promotionRepository;
        this.transactionPort = transactionPort;
        this.cachePort = cachePort;
    }

    public void incrementarUsoPromocion(String code) {
        transactionPort.executeInTransactionVoid(() -> {
            Optional<Promotion> promocionOpt = promotionRepository.findByCodeAndDeletedAtIsNullForUpdate(code);
            if (promocionOpt.isPresent()) {
                Promotion promotion = promocionOpt.get();
                if (!promotion.canBeUsed()) {
                    throw new IllegalStateException(
                            "La promoción alcanzó su límite de uso mientras se procesaba el pedido.");
                }
                promotion.incrementUsageCount();
                promotionRepository.save(promotion);
            }
        });
        cachePort.evictAll(PROMO_CACHES);
    }
}
