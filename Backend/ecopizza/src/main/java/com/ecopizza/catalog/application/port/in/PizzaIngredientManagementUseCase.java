package com.ecopizza.catalog.application.port.in;

import com.ecopizza.catalog.domain.model.PizzaIngredient;
import com.ecopizza.catalog.domain.model.PizzaIngredientId;

import java.util.List;
import java.util.Optional;

public interface PizzaIngredientManagementUseCase {

    List<PizzaIngredient> listarPizzaIngredientes();

    Optional<PizzaIngredient> obtenerPorId(PizzaIngredientId id);

    PizzaIngredient crearPizzaIngrediente(PizzaIngredient pizzaIngredient);

    PizzaIngredient actualizarPizzaIngrediente(PizzaIngredientId id, PizzaIngredient pizzaIngredientActualizado);

    boolean eliminarPizzaIngrediente(PizzaIngredientId id);

    void eliminarRecetaDePizza(Integer pizzaId);

    List<PizzaIngredient> listarPorPizzaId(Integer pizzaId);

    List<PizzaIngredient> listarPorIngredientId(Integer ingredientId);
}
