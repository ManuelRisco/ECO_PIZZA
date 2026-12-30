package com.ecopizza.catalog.domain.port.out;

import com.ecopizza.catalog.domain.model.Ingredient;

import java.util.List;
import java.util.Optional;

public interface IngredientRepositoryPort {

    List<Ingredient> findAll();

    List<Ingredient> findByDeletedAtIsNull();

    Optional<Ingredient> findById(Integer id);

    Optional<Ingredient> findByIdWithLock(Integer id);

    Optional<Ingredient> findByName(String name);

    boolean existsByNameAndDeletedAtIsNull(String name);

    Ingredient save(Ingredient ingredient);
}
