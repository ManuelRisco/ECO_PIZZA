package com.ecopizza.catalog.application.usecase.pizza;

import com.ecopizza.catalog.application.dto.PizzaDTO;
import com.ecopizza.catalog.application.dto.PizzaIngredientDTO;
import com.ecopizza.catalog.application.mapper.PizzaMapper;
import com.ecopizza.catalog.application.port.in.PizzaManagementUseCase;
import com.ecopizza.catalog.domain.model.Ingredient;
import com.ecopizza.catalog.domain.model.Pizza;
import com.ecopizza.catalog.domain.model.PizzaIngredient;
import com.ecopizza.shared.api.PageResponseDTO;
import com.ecopizza.shared.domain.port.out.TransactionPort;
import com.ecopizza.shared.domain.valueobject.PageQuery;
import com.ecopizza.shared.domain.valueobject.PageResult;
import com.ecopizza.shared.exception.ResourceNotFoundException;

import java.util.Collections;
import java.util.List;
import java.util.Map;

public class PizzaCatalogQueryHandler {

    private static final String MSG_NOT_FOUND_PREFIX = "Pizza no encontrada con id: ";

    private final PizzaManagementUseCase pizzaUseCase;
    private final PizzaMapper pizzaMapper;
    private final PizzaRecipeEnricher enricher;
    private final TransactionPort transactionPort;

    public PizzaCatalogQueryHandler(PizzaManagementUseCase pizzaUseCase,
                                    PizzaMapper pizzaMapper,
                                    PizzaRecipeEnricher enricher,
                                    TransactionPort transactionPort) {
        this.pizzaUseCase = pizzaUseCase;
        this.pizzaMapper = pizzaMapper;
        this.enricher = enricher;
        this.transactionPort = transactionPort;
    }

    public List<PizzaDTO> getAllPizzas(boolean includeDeleted) {
        return transactionPort.executeReadOnly(() -> {
            Map<Integer, Ingredient> ingredientMap = enricher.buildIngredientMap();
            Map<Integer, List<PizzaIngredient>> recipesByPizza = enricher.buildRecipesByPizzaMap();
            List<Pizza> pizzas = pizzaUseCase.listarPizzas(includeDeleted);
            List<PizzaDTO> dtos = pizzaMapper.toDtoList(pizzas);
            for (PizzaDTO dto : dtos) {
                enricher.enrichPizzaDto(dto, recipesByPizza.getOrDefault(dto.getId(), Collections.emptyList()), ingredientMap);
            }
            return dtos;
        });
    }

    public PageResponseDTO<PizzaDTO> getAllPizzasPaged(boolean includeDeleted, int page, int size) {
        return transactionPort.executeReadOnly(() -> {
            Map<Integer, Ingredient> ingredientMap = enricher.buildIngredientMap();
            Map<Integer, List<PizzaIngredient>> recipesByPizza = enricher.buildRecipesByPizzaMap();
            int pageIndex = Math.max(0, page > 0 ? page - 1 : page);
            int pageSize = Math.max(1, size);
            PageResult<Pizza> pizzaPage = pizzaUseCase.listarPizzasPaginadas(includeDeleted, PageQuery.of(pageIndex, pageSize));
            List<PizzaDTO> dtos = pizzaMapper.toDtoList(pizzaPage.content());
            for (PizzaDTO dto : dtos) {
                enricher.enrichPizzaDto(dto, recipesByPizza.getOrDefault(dto.getId(), Collections.emptyList()), ingredientMap);
            }
            return PageResponseDTO.from(pizzaPage, dtos);
        });
    }

    public PizzaDTO getPizzaById(Integer id) {
        return transactionPort.executeReadOnly(() -> {
            Pizza pizza = pizzaUseCase.obtenerPorId(id)
                    .orElseThrow(() -> new ResourceNotFoundException(MSG_NOT_FOUND_PREFIX + id));
            PizzaDTO dto = pizzaMapper.toDto(pizza);
            Map<Integer, Ingredient> ingredientMap = enricher.buildIngredientMap();
            enricher.enrichPizzaDto(dto, enricher.getRecipeByPizzaId(id), ingredientMap);
            return dto;
        });
    }

    public List<PizzaIngredientDTO> getPizzaRecipe(Integer id) {
        return transactionPort.executeReadOnly(() -> {
            pizzaUseCase.obtenerPorId(id)
                    .orElseThrow(() -> new ResourceNotFoundException(MSG_NOT_FOUND_PREFIX + id));
            Map<Integer, Ingredient> ingredientMap = enricher.buildIngredientMap();
            return enricher.buildRecipeDtos(id, enricher.getRecipeByPizzaId(id), ingredientMap);
        });
    }
}
