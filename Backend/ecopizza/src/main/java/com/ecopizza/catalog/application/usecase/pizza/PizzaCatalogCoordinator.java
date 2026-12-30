package com.ecopizza.catalog.application.usecase.pizza;

import com.ecopizza.catalog.application.dto.PizzaCreateDTO;
import com.ecopizza.catalog.application.dto.PizzaDTO;
import com.ecopizza.catalog.application.dto.PizzaIngredientDTO;
import com.ecopizza.catalog.application.port.in.PizzaCatalogUseCase;
import com.ecopizza.shared.api.PageResponseDTO;

import java.util.List;

public class PizzaCatalogCoordinator implements PizzaCatalogUseCase {

    private final PizzaCatalogQueryHandler queryHandler;
    private final PizzaCatalogCommandHandler commandHandler;

    public PizzaCatalogCoordinator(PizzaCatalogQueryHandler queryHandler,
                                   PizzaCatalogCommandHandler commandHandler) {
        this.queryHandler = queryHandler;
        this.commandHandler = commandHandler;
    }

    @Override
    public List<PizzaDTO> getAllPizzas(boolean includeDeleted) {
        return queryHandler.getAllPizzas(includeDeleted);
    }

    @Override
    public PageResponseDTO<PizzaDTO> getAllPizzasPaged(boolean includeDeleted, int page, int size) {
        return queryHandler.getAllPizzasPaged(includeDeleted, page, size);
    }

    @Override
    public PizzaDTO getPizzaById(Integer id) {
        return queryHandler.getPizzaById(id);
    }

    @Override
    public List<PizzaIngredientDTO> getPizzaRecipe(Integer id) {
        return queryHandler.getPizzaRecipe(id);
    }

    @Override
    public PizzaDTO updatePizzaRecipe(Integer id, List<PizzaIngredientDTO> recipeItems) {
        return commandHandler.updatePizzaRecipe(id, recipeItems);
    }

    @Override
    public PizzaDTO createPizza(PizzaCreateDTO pizzaDTO) {
        return commandHandler.createPizza(pizzaDTO);
    }

    @Override
    public PizzaDTO updatePizza(Integer id, PizzaCreateDTO pizzaDTO) {
        return commandHandler.updatePizza(id, pizzaDTO);
    }

    @Override
    public void deletePizza(Integer id) {
        commandHandler.deletePizza(id);
    }

    @Override
    public void restorePizza(Integer id) {
        commandHandler.restorePizza(id);
    }
}
