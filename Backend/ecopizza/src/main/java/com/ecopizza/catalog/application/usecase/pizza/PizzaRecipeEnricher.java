package com.ecopizza.catalog.application.usecase.pizza;

import com.ecopizza.catalog.application.dto.PizzaDTO;
import com.ecopizza.catalog.application.dto.PizzaIngredientDTO;
import com.ecopizza.catalog.application.port.in.IngredientManagementUseCase;
import com.ecopizza.catalog.application.port.in.PizzaIngredientManagementUseCase;
import com.ecopizza.catalog.application.port.in.SizeManagementUseCase;
import com.ecopizza.catalog.domain.model.Ingredient;
import com.ecopizza.catalog.domain.model.Pizza;
import com.ecopizza.catalog.domain.model.PizzaIngredient;
import com.ecopizza.catalog.domain.model.PizzaIngredientId;
import com.ecopizza.shared.exception.BadRequestException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public class PizzaRecipeEnricher {

    private final PizzaIngredientManagementUseCase pizzaIngredientUseCase;
    private final IngredientManagementUseCase ingredientUseCase;
    private final SizeManagementUseCase sizeUseCase;

    public PizzaRecipeEnricher(PizzaIngredientManagementUseCase pizzaIngredientUseCase,
                               IngredientManagementUseCase ingredientUseCase,
                               SizeManagementUseCase sizeUseCase) {
        this.pizzaIngredientUseCase = pizzaIngredientUseCase;
        this.ingredientUseCase = ingredientUseCase;
        this.sizeUseCase = sizeUseCase;
    }

    public Map<Integer, Ingredient> buildIngredientMap() {
        return ingredientUseCase.listarIngredientes().stream()
                .collect(Collectors.toMap(Ingredient::getId, Function.identity(), (a, b) -> a));
    }

    public Map<Integer, List<PizzaIngredient>> buildRecipesByPizzaMap() {
        Map<Integer, List<PizzaIngredient>> recipesByPizza = new HashMap<>();
        for (PizzaIngredient pi : pizzaIngredientUseCase.listarPizzaIngredientes()) {
            Integer pId = pi.getId() != null ? pi.getId().getPizzaId() : null;
            if (pId != null) {
                recipesByPizza.computeIfAbsent(pId, k -> new ArrayList<>()).add(pi);
            }
        }
        return recipesByPizza;
    }

    public List<PizzaIngredient> getRecipeByPizzaId(Integer pizzaId) {
        return pizzaIngredientUseCase.listarPorPizzaId(pizzaId);
    }

    public void savePizzaRecipe(Pizza pizza, List<PizzaIngredientDTO> recipeDtos) {
        pizzaIngredientUseCase.eliminarRecetaDePizza(pizza.getId());
        if (recipeDtos == null || recipeDtos.isEmpty()) {
            return;
        }
        Map<Integer, BigDecimal> mergedQuantities = new HashMap<>();
        Map<Integer, Boolean> defaultFlags = new HashMap<>();
        for (PizzaIngredientDTO item : recipeDtos) {
            if (item.getIngredientId() == null) {
                continue;
            }
            BigDecimal qty = item.getQuantity() != null && item.getQuantity().compareTo(BigDecimal.ZERO) > 0
                    ? item.getQuantity()
                    : PizzaIngredient.DEFAULT_QUANTITY;
            mergedQuantities.merge(item.getIngredientId(), qty, BigDecimal::add);
            defaultFlags.put(item.getIngredientId(), item.getIsDefault());
        }

        for (Map.Entry<Integer, BigDecimal> entry : mergedQuantities.entrySet()) {
            Ingredient ing = ingredientUseCase.obtenerPorId(entry.getKey())
                    .orElseThrow(() -> new BadRequestException("Ingrediente no encontrado: " + entry.getKey()));
            PizzaIngredient pi = new PizzaIngredient();
            pi.setId(new PizzaIngredientId(pizza.getId(), ing.getId()));
            pi.setPizza(pizza);
            pi.setIngredient(ing);
            pi.setIsDefault(defaultFlags.getOrDefault(ing.getId(), true));
            pi.setQuantity(entry.getValue());
            pizzaIngredientUseCase.crearPizzaIngrediente(pi);
        }
    }

    public List<PizzaIngredientDTO> buildRecipeDtos(Integer pizzaId,
                                                    List<PizzaIngredient> recipeList,
                                                    Map<Integer, Ingredient> ingredientMap) {
        List<PizzaIngredientDTO> result = new ArrayList<>();
        for (PizzaIngredient pi : recipeList) {
            Integer ingId = pi.getId() != null ? pi.getId().getIngredientId() : null;
            Ingredient ing = ingId != null ? ingredientMap.get(ingId) : pi.getIngredient();
            PizzaIngredientDTO itemDto = new PizzaIngredientDTO();
            itemDto.setPizzaId(pizzaId);
            itemDto.setIngredientId(ingId);
            itemDto.setIsDefault(pi.getIsDefault());
            BigDecimal qty = pi.effectiveQuantity();
            itemDto.setQuantity(qty);
            if (ing != null) {
                itemDto.setIngredientName(ing.getName());
                itemDto.setUnit(ing.getUnit() != null ? ing.getUnit() : "g");
                BigDecimal uCost = ing.getUnitCost() != null ? ing.getUnitCost() : BigDecimal.ZERO;
                itemDto.setUnitCost(uCost);
                itemDto.setStockQuantity(ing.getStockQuantity() != null ? ing.getStockQuantity() : BigDecimal.ZERO);
                itemDto.setLineCost(qty.multiply(uCost).setScale(2, RoundingMode.HALF_UP));
            } else {
                itemDto.setUnit("g");
                itemDto.setUnitCost(BigDecimal.ZERO);
                itemDto.setStockQuantity(BigDecimal.ZERO);
                itemDto.setLineCost(BigDecimal.ZERO);
            }
            result.add(itemDto);
        }
        return result;
    }

    public void enrichPizzaDto(PizzaDTO dto, List<PizzaIngredient> recipeList, Map<Integer, Ingredient> ingredientMap) {
        List<PizzaIngredientDTO> recipeDtos = buildRecipeDtos(dto.getId(), recipeList, ingredientMap);
        dto.setRecipe(recipeDtos);
        dto.setRecipeCount(recipeDtos.size());

        List<String> visibleIngredientNames = new ArrayList<>();
        BigDecimal totalCost = BigDecimal.ZERO;
        int minProducible = recipeDtos.isEmpty() ? 0 : Integer.MAX_VALUE;

        for (PizzaIngredientDTO item : recipeDtos) {
            Ingredient ing = item.getIngredientId() != null ? ingredientMap.get(item.getIngredientId()) : null;
            if (item.getIngredientName() != null && !item.getIngredientName().equalsIgnoreCase("Masa Fresca")) {
                visibleIngredientNames.add(item.getIngredientName());
            }
            BigDecimal qty = item.getQuantity() != null ? item.getQuantity() : BigDecimal.ZERO;
            BigDecimal uCost = item.getUnitCost() != null ? item.getUnitCost() : BigDecimal.ZERO;
            totalCost = totalCost.add(qty.multiply(uCost));

            if (ing == null || !ing.isAvailable() || ing.getDeletedAt() != null || qty.compareTo(BigDecimal.ZERO) <= 0) {
                minProducible = 0;
            } else {
                int possible = ing.maxProducibleUnitsForQuantity(qty);
                minProducible = Math.min(minProducible, possible);
            }
        }

        if (minProducible == Integer.MAX_VALUE) {
            minProducible = 0;
        }

        int totalDoughAvailable = sizeUseCase.listarSizes().stream()
                .mapToInt(s -> s.getStockQuantity() != null ? s.getStockQuantity() : 0)
                .sum();

        int effectiveStock = (minProducible > 0 && totalDoughAvailable > 0)
                ? Math.min(minProducible, totalDoughAvailable)
                : 0;

        BigDecimal roundedCost = totalCost.setScale(2, RoundingMode.HALF_UP);
        dto.setIngredients(visibleIngredientNames);
        dto.setProductionCost(roundedCost);
        dto.setAvailableStock(effectiveStock);
        dto.setOutOfStock(!dto.getIsAvailable() || effectiveStock <= 0);
        dto.setLowStock(!dto.isOutOfStock() && effectiveStock <= 10);

        if (dto.getPrice() != null && dto.getPrice().compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal margin = dto.getPrice().subtract(roundedCost)
                    .multiply(new BigDecimal("100"))
                    .divide(dto.getPrice(), 2, RoundingMode.HALF_UP);
            dto.setProfitMargin(margin);
        } else {
            dto.setProfitMargin(BigDecimal.ZERO);
        }
    }
}
