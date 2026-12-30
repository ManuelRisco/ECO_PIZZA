package com.ecopizza.catalog.infrastructure.out.persistence.mapper;

import com.ecopizza.catalog.domain.model.Ingredient;
import com.ecopizza.catalog.infrastructure.out.persistence.entity.IngredientJpaEntity;

public final class IngredientPersistenceMapper {

    private IngredientPersistenceMapper() {
    }

    public static Ingredient toDomain(IngredientJpaEntity e) {
        if (e == null) {
            return null;
        }
        return new Ingredient(
                e.getId(),
                e.getName(),
                e.getExtraCost(),
                e.isAvailable(),
                e.getUnit(),
                e.getStockQuantity(),
                e.getMinStock(),
                e.getUnitCost(),
                e.getExtraPortionQuantity(),
                e.isAllowAsExtra(),
                e.getCreatedAt(),
                e.getUpdatedAt(),
                e.getDeletedAt()
        );
    }

    public static IngredientJpaEntity toEntity(Ingredient d) {
        if (d == null) {
            return null;
        }
        IngredientJpaEntity e = new IngredientJpaEntity();
        e.setId(d.getId());
        e.setName(d.getName());
        e.setExtraCost(d.getExtraCost());
        e.setAvailable(d.isAvailable());
        e.setUnit(d.getUnit());
        e.setStockQuantity(d.getStockQuantity());
        e.setMinStock(d.getMinStock());
        e.setUnitCost(d.getUnitCost());
        e.setExtraPortionQuantity(d.getExtraPortionQuantity());
        e.setAllowAsExtra(d.isAllowAsExtra());
        e.setCreatedAt(d.getCreatedAt());
        e.setUpdatedAt(d.getUpdatedAt());
        e.setDeletedAt(d.getDeletedAt());
        return e;
    }
}
