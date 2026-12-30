package com.ecopizza.catalog.application.usecase.promotion;

import com.ecopizza.catalog.domain.model.Promotion;
import com.ecopizza.catalog.domain.port.out.PromotionRepositoryPort;
import com.ecopizza.shared.domain.port.out.CachePort;
import com.ecopizza.shared.domain.port.out.TransactionPort;
import com.ecopizza.shared.domain.valueobject.PageQuery;
import com.ecopizza.shared.domain.valueobject.PageResult;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class PromotionCrudHandler {

    private static final String MSG_PROMO_NOT_FOUND = "Promoción no encontrada";
    private static final String CACHE_ALL = "allPromotions";
    private static final String CACHE_ACTIVE = "activePromotions";
    private static final String CACHE_BY_TYPE = "promotionsByType";
    private static final List<String> PROMO_CACHES = List.of(CACHE_ALL, CACHE_ACTIVE, CACHE_BY_TYPE);

    private final PromotionRepositoryPort promotionRepository;
    private final TransactionPort transactionPort;
    private final CachePort cachePort;

    public PromotionCrudHandler(PromotionRepositoryPort promotionRepository,
                                TransactionPort transactionPort,
                                CachePort cachePort) {
        this.promotionRepository = promotionRepository;
        this.transactionPort = transactionPort;
        this.cachePort = cachePort;
    }

    public List<Promotion> listarPromociones() {
        return cachePort.getOrCompute(CACHE_ALL, "all",
                () -> transactionPort.executeReadOnly(promotionRepository::findByDeletedAtIsNull));
    }

    public List<Promotion> listarPromociones(boolean includeDeleted) {
        return transactionPort.executeReadOnly(() -> includeDeleted
                ? promotionRepository.findAll()
                : promotionRepository.findByDeletedAtIsNull());
    }

    public PageResult<Promotion> listarPromocionesPaginadas(boolean includeDeleted, PageQuery query) {
        return transactionPort.executeReadOnly(() -> includeDeleted
                ? promotionRepository.findAll(query)
                : promotionRepository.findByDeletedAtIsNull(query));
    }

    public PageResult<Promotion> listarActivasPaginadas(PageQuery query) {
        return transactionPort.executeReadOnly(
                () -> promotionRepository.findActivePromotions(LocalDateTime.now(), query));
    }

    public List<Promotion> listarPromocionesActivas() {
        return cachePort.getOrCompute(CACHE_ACTIVE, "all",
                () -> transactionPort.executeReadOnly(
                        () -> promotionRepository.findActivePromotions(LocalDateTime.now())));
    }

    public List<Promotion> listarPromocionesActivasPorTipo(Promotion.ApplicableTo tipo) {
        return cachePort.getOrCompute(CACHE_BY_TYPE, tipo.name(),
                () -> transactionPort.executeReadOnly(
                        () -> promotionRepository.findActivePromotionsByType(LocalDateTime.now(), tipo)));
    }

    public Optional<Promotion> obtenerPorId(Integer id) {
        if (id == null) {
            return Optional.empty();
        }
        return transactionPort.executeReadOnly(() -> promotionRepository.findById(id)
                .filter(promotion -> promotion.getDeletedAt() == null));
    }

    public Optional<Promotion> obtenerPorCodigo(String code) {
        return transactionPort.executeReadOnly(
                () -> promotionRepository.findByCodeAndDeletedAtIsNull(code));
    }

    public Promotion crearPromocion(Promotion promotion) {
        Promotion saved = transactionPort.executeInTransaction(() -> {
            if (promotionRepository.existsByCodeAndDeletedAtIsNull(promotion.getCode())) {
                throw new IllegalArgumentException("Ya existe una promoción con ese código");
            }

            Optional<Promotion> softDeleted = promotionRepository.findByCode(promotion.getCode());
            if (softDeleted.isPresent() && softDeleted.get().getDeletedAt() != null) {
                Promotion existing = softDeleted.get();
                existing.setDeletedAt(null);
                existing.copyConfigurationFrom(promotion);
                return promotionRepository.save(existing);
            }

            promotion.validateDateRange();
            return promotionRepository.save(promotion);
        });
        cachePort.evictAll(PROMO_CACHES);
        return saved;
    }

    public Promotion actualizarPromocion(Integer id, Promotion promocionActualizada) {
        Promotion saved = transactionPort.executeInTransaction(() -> {
            Promotion promotion = obtenerPorId(id)
                    .orElseThrow(() -> new IllegalArgumentException(MSG_PROMO_NOT_FOUND));

            if (!promotion.getCode().equals(promocionActualizada.getCode())
                    && promotionRepository.existsByCodeAndDeletedAtIsNull(promocionActualizada.getCode())) {
                throw new IllegalArgumentException("Ya existe una promoción activa con ese código");
            }

            promotion.copyConfigurationFrom(promocionActualizada);
            return promotionRepository.save(promotion);
        });
        cachePort.evictAll(PROMO_CACHES);
        return saved;
    }

    public void eliminarPromocion(Integer id) {
        transactionPort.executeInTransactionVoid(() -> {
            Promotion promotion = obtenerPorId(id)
                    .orElseThrow(() -> new IllegalArgumentException(MSG_PROMO_NOT_FOUND));
            promotion.softDelete();
            promotionRepository.save(promotion);
        });
        cachePort.evictAll(PROMO_CACHES);
    }

    public boolean restaurarPromocion(Integer id) {
        if (id == null) {
            return false;
        }
        boolean restored = transactionPort.executeInTransaction(() -> {
            Optional<Promotion> promoOpt = promotionRepository.findById(id);
            if (promoOpt.isEmpty()) {
                return false;
            }
            Promotion promotion = promoOpt.get();
            promotion.restore();
            promotionRepository.save(promotion);
            return true;
        });
        if (restored) {
            cachePort.evictAll(PROMO_CACHES);
        }
        return restored;
    }

    public Promotion activarPromocion(Integer id) {
        Promotion saved = transactionPort.executeInTransaction(() -> {
            Promotion promotion = obtenerPorId(id)
                    .orElseThrow(() -> new IllegalArgumentException(MSG_PROMO_NOT_FOUND));
            promotion.activate();
            return promotionRepository.save(promotion);
        });
        cachePort.evictAll(PROMO_CACHES);
        return saved;
    }

    public Promotion desactivarPromocion(Integer id) {
        Promotion saved = transactionPort.executeInTransaction(() -> {
            Promotion promotion = obtenerPorId(id)
                    .orElseThrow(() -> new IllegalArgumentException(MSG_PROMO_NOT_FOUND));
            promotion.deactivate();
            return promotionRepository.save(promotion);
        });
        cachePort.evictAll(PROMO_CACHES);
        return saved;
    }

    public List<Promotion> obtenerPromocionesProximasAVencer(int dias) {
        return transactionPort.executeReadOnly(() -> {
            LocalDateTime now = LocalDateTime.now();
            return promotionRepository.findExpiringPromotions(now, now.plusDays(dias));
        });
    }

    public boolean existePorCodigo(String code) {
        return transactionPort.executeReadOnly(
                () -> promotionRepository.existsByCodeAndDeletedAtIsNull(code));
    }
}
