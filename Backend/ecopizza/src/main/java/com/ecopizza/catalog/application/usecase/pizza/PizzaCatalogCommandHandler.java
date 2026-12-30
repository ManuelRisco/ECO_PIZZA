package com.ecopizza.catalog.application.usecase.pizza;

import com.ecopizza.catalog.application.dto.PizzaCreateDTO;
import com.ecopizza.catalog.application.dto.PizzaDTO;
import com.ecopizza.catalog.application.dto.PizzaIngredientDTO;
import com.ecopizza.catalog.application.mapper.PizzaMapper;
import com.ecopizza.catalog.application.port.in.CategoryManagementUseCase;
import com.ecopizza.catalog.application.port.in.PizzaManagementUseCase;
import com.ecopizza.catalog.domain.model.Category;
import com.ecopizza.catalog.domain.model.Ingredient;
import com.ecopizza.catalog.domain.model.Pizza;
import com.ecopizza.shared.domain.port.out.TransactionPort;
import com.ecopizza.shared.exception.BadRequestException;
import com.ecopizza.shared.exception.ResourceNotFoundException;

import java.util.List;
import java.util.Map;

public class PizzaCatalogCommandHandler {

    private static final String MSG_NOT_FOUND_PREFIX = "Pizza no encontrada con id: ";

    private final PizzaManagementUseCase pizzaUseCase;
    private final CategoryManagementUseCase categoryUseCase;
    private final PizzaMapper pizzaMapper;
    private final PizzaRecipeEnricher enricher;
    private final TransactionPort transactionPort;

    public PizzaCatalogCommandHandler(PizzaManagementUseCase pizzaUseCase,
                                      CategoryManagementUseCase categoryUseCase,
                                      PizzaMapper pizzaMapper,
                                      PizzaRecipeEnricher enricher,
                                      TransactionPort transactionPort) {
        this.pizzaUseCase = pizzaUseCase;
        this.categoryUseCase = categoryUseCase;
        this.pizzaMapper = pizzaMapper;
        this.enricher = enricher;
        this.transactionPort = transactionPort;
    }

    public PizzaDTO updatePizzaRecipe(Integer id, List<PizzaIngredientDTO> recipeItems) {
        return transactionPort.executeInTransaction(() -> {
            Pizza pizza = pizzaUseCase.obtenerPorId(id)
                    .orElseThrow(() -> new ResourceNotFoundException(MSG_NOT_FOUND_PREFIX + id));

            enricher.savePizzaRecipe(pizza, recipeItems);

            Map<Integer, Ingredient> ingredientMap = enricher.buildIngredientMap();
            PizzaDTO dto = pizzaMapper.toDto(pizza);
            enricher.enrichPizzaDto(dto, enricher.getRecipeByPizzaId(id), ingredientMap);
            return dto;
        });
    }

    public PizzaDTO createPizza(PizzaCreateDTO pizzaDTO) {
        return transactionPort.executeInTransaction(() -> {
            if (pizzaDTO.getName() == null || pizzaDTO.getName().isBlank()) {
                throw new BadRequestException("El nombre de la pizza es obligatorio");
            }
            if (pizzaDTO.getCategoryId() == null) {
                throw new BadRequestException("La categor\u00eda de la pizza es obligatoria");
            }
            if (pizzaUseCase.existsByName(pizzaDTO.getName())) {
                throw new BadRequestException("El nombre de la pizza ya existe");
            }

            Category category = categoryUseCase.obtenerPorId(pizzaDTO.getCategoryId())
                    .orElseThrow(() -> new BadRequestException("Categor\u00eda no encontrada"));

            Pizza pizza = pizzaMapper.toEntity(pizzaDTO);
            pizza.setCategory(category);

            Pizza nuevaPizza = pizzaUseCase.crearPizza(pizza);
            if (pizzaDTO.getRecipe() != null) {
                enricher.savePizzaRecipe(nuevaPizza, pizzaDTO.getRecipe());
            }

            Map<Integer, Ingredient> ingredientMap = enricher.buildIngredientMap();
            PizzaDTO responseDto = pizzaMapper.toDto(nuevaPizza);
            enricher.enrichPizzaDto(responseDto, enricher.getRecipeByPizzaId(nuevaPizza.getId()), ingredientMap);
            return responseDto;
        });
    }

    public PizzaDTO updatePizza(Integer id, PizzaCreateDTO pizzaDTO) {
        return transactionPort.executeInTransaction(() -> {
            Pizza pizzaExistente = pizzaUseCase.obtenerPorId(id)
                    .orElseThrow(() -> new ResourceNotFoundException(MSG_NOT_FOUND_PREFIX + id));

            if (pizzaDTO.getCategoryId() != null) {
                Category category = categoryUseCase.obtenerPorId(pizzaDTO.getCategoryId())
                        .orElseThrow(() -> new BadRequestException("Categor\u00eda no encontrada"));
                pizzaExistente.setCategory(category);
            }

            pizzaMapper.updateEntityFromDto(pizzaDTO, pizzaExistente);
            Pizza pizzaActualizada = pizzaUseCase.actualizarPizza(id, pizzaExistente);

            if (pizzaDTO.getRecipe() != null) {
                enricher.savePizzaRecipe(pizzaActualizada, pizzaDTO.getRecipe());
            }

            Map<Integer, Ingredient> ingredientMap = enricher.buildIngredientMap();
            PizzaDTO responseDto = pizzaMapper.toDto(pizzaActualizada);
            enricher.enrichPizzaDto(responseDto, enricher.getRecipeByPizzaId(id), ingredientMap);
            return responseDto;
        });
    }

    public void deletePizza(Integer id) {
        transactionPort.executeInTransactionVoid(() -> {
            if (!pizzaUseCase.eliminarPizza(id)) {
                throw new ResourceNotFoundException(MSG_NOT_FOUND_PREFIX + id);
            }
        });
    }

    public void restorePizza(Integer id) {
        transactionPort.executeInTransactionVoid(() -> {
            if (!pizzaUseCase.restaurarPizza(id)) {
                throw new ResourceNotFoundException(MSG_NOT_FOUND_PREFIX + id);
            }
        });
    }
}
