package com.ecopizza.inventory.infrastructure.out.persistence.mapper;

import com.ecopizza.inventory.domain.model.ProductLoss;
import com.ecopizza.inventory.infrastructure.out.persistence.entity.ProductLossJpaEntity;

public final class ProductLossPersistenceMapper {

    private ProductLossPersistenceMapper() {
    }

    public static ProductLoss toDomain(ProductLossJpaEntity e) {
        if (e == null) {
            return null;
        }
        return new ProductLoss(
                e.getId(),
                e.getItemType(),
                e.getIngredientId(),
                e.getExtraId(),
                e.getPizzaId(),
                e.getSizeId(),
                e.getOrderId(),
                e.getItemName(),
                e.getUnit(),
                e.getQuantity(),
                e.getUnitCost(),
                e.getTotalLossCost(),
                e.getCategory(),
                e.getReason(),
                e.getReportedByUserId(),
                e.getLossDate(),
                e.getCreatedAt()
        );
    }

    public static ProductLossJpaEntity toEntity(ProductLoss d) {
        if (d == null) {
            return null;
        }
        ProductLossJpaEntity e = new ProductLossJpaEntity();
        e.setId(d.getId());
        e.setItemType(d.getItemType());
        e.setIngredientId(d.getIngredientId());
        e.setExtraId(d.getExtraId());
        e.setPizzaId(d.getPizzaId());
        e.setSizeId(d.getSizeId());
        e.setOrderId(d.getOrderId());
        e.setItemName(d.getItemName());
        e.setUnit(d.getUnit());
        e.setQuantity(d.getQuantity());
        e.setUnitCost(d.getUnitCost());
        e.setTotalLossCost(d.getTotalLossCost());
        e.setCategory(d.getCategory());
        e.setReason(d.getReason());
        e.setReportedByUserId(d.getReportedByUserId());
        e.setLossDate(d.getLossDate());
        e.setCreatedAt(d.getCreatedAt());
        return e;
    }
}
