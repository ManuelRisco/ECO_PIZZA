package com.ecopizza.catalog.application.port.in;

import com.ecopizza.catalog.application.dto.PizzaCreateDTO;
import com.ecopizza.catalog.application.dto.PizzaDTO;
import com.ecopizza.catalog.application.dto.PizzaIngredientDTO;
import com.ecopizza.shared.api.PageResponseDTO;

import java.util.List;

public interface PizzaCatalogUseCase {

    List<PizzaDTO> getAllPizzas(boolean includeDeleted);

    PageResponseDTO<PizzaDTO> getAllPizzasPaged(boolean includeDeleted, int page, int size);

    PizzaDTO getPizzaById(Integer id);

    List<PizzaIngredientDTO> getPizzaRecipe(Integer id);

    PizzaDTO updatePizzaRecipe(Integer id, List<PizzaIngredientDTO> recipeItems);

    PizzaDTO createPizza(PizzaCreateDTO pizzaDTO);

    PizzaDTO updatePizza(Integer id, PizzaCreateDTO pizzaDTO);

    void deletePizza(Integer id);

    void restorePizza(Integer id);
}
