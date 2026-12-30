package com.ecopizza.catalog.infrastructure.out.persistence.mapper;

import com.ecopizza.catalog.domain.model.Category;
import com.ecopizza.catalog.domain.model.Pizza;
import com.ecopizza.catalog.infrastructure.out.persistence.entity.PizzaJpaEntity;
import org.hibernate.Hibernate;

public final class PizzaPersistenceMapper {

    private PizzaPersistenceMapper() {
    }

    public static Pizza toDomain(PizzaJpaEntity e) {
        if (e == null) {
            return null;
        }
        Category category = null;
        if (e.getCategory() != null) {
            if (Hibernate.isInitialized(e.getCategory())) {
                category = CategoryPersistenceMapper.toDomain(e.getCategory());
            } else {
                category = new Category();
                category.setId(e.getCategory().getId());
            }
        }
        return new Pizza(
                e.getId(),
                category,
                e.getName(),
                e.getDescription(),
                e.getImageUrl(),
                e.getPrice(),
                e.getIsAvailable(),
                e.getIsPopular(),
                e.getCreatedAt(),
                e.getUpdatedAt(),
                e.getDeletedAt()
        );
    }

    public static PizzaJpaEntity toEntity(Pizza d) {
        if (d == null) {
            return null;
        }
        PizzaJpaEntity e = new PizzaJpaEntity();
        e.setId(d.getId());
        e.setName(d.getName());
        e.setDescription(d.getDescription());
        e.setImageUrl(d.getImageUrl());
        e.setPrice(d.getPrice());
        e.setIsAvailable(d.getIsAvailable());
        e.setIsPopular(d.getIsPopular());
        e.setCreatedAt(d.getCreatedAt());
        e.setUpdatedAt(d.getUpdatedAt());
        e.setDeletedAt(d.getDeletedAt());
        return e;
    }
}
