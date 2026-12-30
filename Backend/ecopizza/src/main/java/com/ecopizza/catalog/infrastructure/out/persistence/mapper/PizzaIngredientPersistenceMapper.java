package com.ecopizza.catalog.infrastructure.out.persistence.mapper;

import com.ecopizza.catalog.domain.model.Ingredient;
import com.ecopizza.catalog.domain.model.Pizza;
import com.ecopizza.catalog.domain.model.PizzaIngredient;
import com.ecopizza.catalog.domain.model.PizzaIngredientId;
import com.ecopizza.catalog.infrastructure.out.persistence.entity.PizzaIngredientIdEmbeddable;
import com.ecopizza.catalog.infrastructure.out.persistence.entity.PizzaIngredientJpaEntity;
import org.hibernate.Hibernate;

public final class PizzaIngredientPersistenceMapper {

    private PizzaIngredientPersistenceMapper() {
    }

    public static PizzaIngredientIdEmbeddable toEmbeddableId(PizzaIngredientId id) {
        if (id == null) {
            return null;
        }
        return new PizzaIngredientIdEmbeddable(id.getPizzaId(), id.getIngredientId());
    }

    public static PizzaIngredientId toDomainId(PizzaIngredientIdEmbeddable id) {
        if (id == null) {
            return null;
        }
        return new PizzaIngredientId(id.getPizzaId(), id.getIngredientId());
    }

    public static PizzaIngredient toDomain(PizzaIngredientJpaEntity e) {
        if (e == null) {
            return null;
        }
        Integer pizzaId = e.getId() != null ? e.getId().getPizzaId() : null;
        Integer ingredientId = e.getId() != null ? e.getId().getIngredientId() : null;

        Pizza pizza = null;
        if (pizzaId != null) {
            pizza = new Pizza();
            pizza.setId(pizzaId);
        }

        Ingredient ingredient = null;
        if (e.getIngredient() != null && Hibernate.isInitialized(e.getIngredient())) {
            ingredient = IngredientPersistenceMapper.toDomain(e.getIngredient());
        } else if (ingredientId != null) {
            ingredient = new Ingredient();
            ingredient.setId(ingredientId);
        }

        return new PizzaIngredient(
                toDomainId(e.getId()),
                pizza,
                ingredient,
                e.getIsDefault(),
                e.getQuantity(),
                e.getCreatedAt()
        );
    }

    public static PizzaIngredientJpaEntity toEntity(PizzaIngredient d) {
        if (d == null) {
            return null;
        }
        PizzaIngredientJpaEntity e = new PizzaIngredientJpaEntity();
        e.setId(toEmbeddableId(d.getId()));
        e.setIsDefault(d.getIsDefault());
        e.setQuantity(d.getQuantity());
        e.setCreatedAt(d.getCreatedAt());
        return e;
    }
}
