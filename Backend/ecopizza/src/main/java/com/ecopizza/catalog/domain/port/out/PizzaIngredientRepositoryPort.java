package com.ecopizza.catalog.domain.port.out;

import com.ecopizza.catalog.domain.model.PizzaIngredient;
import com.ecopizza.catalog.domain.model.PizzaIngredientId;

import java.util.List;
import java.util.Optional;

public interface PizzaIngredientRepositoryPort {

    List<PizzaIngredient> findAll();

    Optional<PizzaIngredient> findById(PizzaIngredientId id);

    List<PizzaIngredient> findByPizzaId(Integer pizzaId);

    List<PizzaIngredient> findByIngredientId(Integer ingredientId);

    boolean existsById(PizzaIngredientId id);

    PizzaIngredient save(PizzaIngredient pizzaIngredient);

    void deleteById(PizzaIngredientId id);

    void deleteAllByPizzaIdAndFlush(Integer pizzaId);
}
