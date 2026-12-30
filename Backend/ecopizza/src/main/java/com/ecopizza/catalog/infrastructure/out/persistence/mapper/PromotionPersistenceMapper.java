package com.ecopizza.catalog.infrastructure.out.persistence.mapper;

import com.ecopizza.catalog.domain.model.Promotion;
import com.ecopizza.catalog.infrastructure.out.persistence.entity.PromotionJpaEntity;

public final class PromotionPersistenceMapper {

    private PromotionPersistenceMapper() {
    }

    public static Promotion toDomain(PromotionJpaEntity e) {
        if (e == null) {
            return null;
        }
        return new Promotion(
                e.getId(),
                e.getCode(),
                e.getName(),
                e.getDescription(),
                e.getDiscountType(),
                e.getDiscountValue(),
                e.getFinalPrice(),
                e.getMinPurchase(),
                e.getMaxDiscount(),
                e.getIsActive(),
                e.getStartDate(),
                e.getEndDate(),
                e.getUsageLimit(),
                e.getUsageCount(),
                e.getApplicableTo(),
                e.getCreatedAt(),
                e.getUpdatedAt(),
                e.getDeletedAt()
        );
    }

    public static PromotionJpaEntity toEntity(Promotion d) {
        if (d == null) {
            return null;
        }
        PromotionJpaEntity e = new PromotionJpaEntity();
        e.setId(d.getId());
        e.setCode(d.getCode());
        e.setName(d.getName());
        e.setDescription(d.getDescription());
        e.setDiscountType(d.getDiscountType());
        e.setDiscountValue(d.getDiscountValue());
        e.setFinalPrice(d.getFinalPrice());
        e.setMinPurchase(d.getMinPurchase());
        e.setMaxDiscount(d.getMaxDiscount());
        e.setIsActive(d.getIsActive());
        e.setStartDate(d.getStartDate());
        e.setEndDate(d.getEndDate());
        e.setUsageLimit(d.getUsageLimit());
        e.setUsageCount(d.getUsageCount());
        e.setApplicableTo(d.getApplicableTo());
        e.setCreatedAt(d.getCreatedAt());
        e.setUpdatedAt(d.getUpdatedAt());
        e.setDeletedAt(d.getDeletedAt());
        return e;
    }
}
