package com.ecopizza.catalog.domain.port.out;

import com.ecopizza.catalog.domain.model.Promotion;
import com.ecopizza.shared.domain.valueobject.PageQuery;
import com.ecopizza.shared.domain.valueobject.PageResult;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PromotionRepositoryPort {

    List<Promotion> findAll();

    List<Promotion> findByDeletedAtIsNull();

    PageResult<Promotion> findAll(PageQuery query);

    PageResult<Promotion> findByDeletedAtIsNull(PageQuery query);

    List<Promotion> findActivePromotions(LocalDateTime now);

    PageResult<Promotion> findActivePromotions(LocalDateTime now, PageQuery query);

    List<Promotion> findActivePromotionsByType(LocalDateTime now, Promotion.ApplicableTo applicableTo);

    List<Promotion> findExpiringPromotions(LocalDateTime now, LocalDateTime futureDate);

    Optional<Promotion> findById(Integer id);

    Optional<Promotion> findByCode(String code);

    Optional<Promotion> findByCodeAndDeletedAtIsNull(String code);

    Optional<Promotion> findByCodeAndDeletedAtIsNullForUpdate(String code);

    boolean existsByCodeAndDeletedAtIsNull(String code);

    Promotion save(Promotion promotion);
}
