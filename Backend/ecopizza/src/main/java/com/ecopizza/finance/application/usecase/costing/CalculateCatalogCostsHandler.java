package com.ecopizza.finance.application.usecase.costing;

import com.ecopizza.finance.application.dto.ProductionCatalogCostDTO;
import com.ecopizza.finance.application.port.out.ProductionCatalogReadPort;
import com.ecopizza.finance.application.port.out.ProductionCatalogReadPort.ExtraCatalogItem;
import com.ecopizza.finance.application.port.out.ProductionCatalogReadPort.IngredientCatalogItem;
import com.ecopizza.finance.application.port.out.ProductionCatalogReadPort.PizzaCatalogItem;
import com.ecopizza.finance.application.port.out.ProductionCatalogReadPort.PizzaRecipeItemSnapshot;
import com.ecopizza.finance.application.port.out.ProductionCatalogReadPort.SizeCatalogItem;
import com.ecopizza.finance.domain.model.CatalogItemEconomics;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public class CalculateCatalogCostsHandler {

    private final ProductionCatalogReadPort catalogReadPort;

    public CalculateCatalogCostsHandler(ProductionCatalogReadPort catalogReadPort) {
        this.catalogReadPort = catalogReadPort;
    }

    public ProductionCatalogCostDTO getCatalogCosts() {
        List<PizzaCatalogItem> pizzas = catalogReadPort.findActivePizzas();
        List<SizeCatalogItem> sizes = catalogReadPort.findActiveSizes();
        List<ExtraCatalogItem> extras = catalogReadPort.findActiveExtrasOrdered();
        Map<Integer, IngredientCatalogItem> ingMap = catalogReadPort.findActiveIngredients().stream()
                .collect(Collectors.toMap(IngredientCatalogItem::id, Function.identity(), (a, b) -> a));

        Map<Integer, List<PizzaRecipeItemSnapshot>> recipesByPizza = new HashMap<>();
        for (PizzaRecipeItemSnapshot pi : catalogReadPort.findAllRecipes()) {
            if (pi.pizzaId() != null) {
                recipesByPizza.computeIfAbsent(pi.pizzaId(), k -> new ArrayList<>()).add(pi);
            }
        }

        List<ProductionCatalogCostDTO.PizzaSizeCostDTO> pizzaCosts = new ArrayList<>();
        for (PizzaCatalogItem pizza : pizzas) {
            List<PizzaRecipeItemSnapshot> recipe = recipesByPizza.getOrDefault(pizza.id(), Collections.emptyList());
            int pizzaBaseStock = computeBaseProducibleStock(recipe, ingMap);

            for (SizeCatalogItem size : sizes) {
                pizzaCosts.add(buildPizzaSizeCostRow(pizza, size, recipe, ingMap, pizzaBaseStock));
            }
        }

        List<ProductionCatalogCostDTO.ExtraCostDTO> extraCosts = extras.stream()
                .map(this::buildExtraCostRow)
                .toList();

        ProductionCatalogCostDTO response = new ProductionCatalogCostDTO();
        response.setPizzaCosts(pizzaCosts);
        response.setExtraCosts(extraCosts);
        return response;
    }

    private int computeBaseProducibleStock(List<PizzaRecipeItemSnapshot> recipe,
                                           Map<Integer, IngredientCatalogItem> ingMap) {
        if (recipe.isEmpty()) {
            return 0;
        }
        int pizzaBaseStock = Integer.MAX_VALUE;
        for (PizzaRecipeItemSnapshot pi : recipe) {
            IngredientCatalogItem ing = pi.ingredientId() != null ? ingMap.get(pi.ingredientId()) : null;
            if (ing == null) {
                return 0;
            }
            int possible = CatalogItemEconomics.calculateIngredientMaxUnits(
                    ing.available(), ing.deleted(), ing.stockQuantity(), pi.quantity());
            pizzaBaseStock = Math.min(pizzaBaseStock, possible);
        }
        return pizzaBaseStock == Integer.MAX_VALUE ? 0 : pizzaBaseStock;
    }

    private ProductionCatalogCostDTO.PizzaSizeCostDTO buildPizzaSizeCostRow(
            PizzaCatalogItem pizza,
            SizeCatalogItem size,
            List<PizzaRecipeItemSnapshot> recipe,
            Map<Integer, IngredientCatalogItem> ingMap,
            int pizzaBaseStock) {
        BigDecimal multiplier = CatalogItemEconomics.effectiveMultiplier(size.recipeMultiplier());
        BigDecimal salePrice = CatalogItemEconomics.calculateSalePrice(pizza.price(), size.extraCost());

        BigDecimal directCost = BigDecimal.ZERO;
        List<ProductionCatalogCostDTO.RecipeLineCostDTO> lines = new ArrayList<>();

        for (PizzaRecipeItemSnapshot pi : recipe) {
            Integer ingId = pi.ingredientId();
            IngredientCatalogItem ing = ingId != null ? ingMap.get(ingId) : null;
            BigDecimal scaledQty = CatalogItemEconomics.calculateScaledQuantity(pi.quantity(), multiplier);
            BigDecimal uCost = (ing != null && ing.unitCost() != null) ? ing.unitCost() : BigDecimal.ZERO;
            BigDecimal lineCost = CatalogItemEconomics.calculateLineCost(scaledQty, uCost);
            directCost = directCost.add(scaledQty.multiply(uCost));

            ProductionCatalogCostDTO.RecipeLineCostDTO lineDto = new ProductionCatalogCostDTO.RecipeLineCostDTO();
            lineDto.setIngredientId(ingId);
            lineDto.setIngredientName(ing != null ? ing.name() : "Ingrediente #" + ingId);
            lineDto.setUnit(ing != null && ing.unit() != null ? ing.unit() : "g");
            lineDto.setQuantityPerUnit(scaledQty);
            lineDto.setUnitCost(uCost);
            lineDto.setLineCost(lineCost);
            lines.add(lineDto);
        }

        BigDecimal roundedDirect = directCost.setScale(2, RoundingMode.HALF_UP);
        BigDecimal unitProfit = CatalogItemEconomics.calculateUnitProfit(salePrice, roundedDirect);
        BigDecimal margin = CatalogItemEconomics.calculateMarginPercent(unitProfit, salePrice);
        int maxProducible = CatalogItemEconomics.calculateEffectiveProducibleUnits(
                pizza.available(), !recipe.isEmpty(), pizzaBaseStock, size.stockQuantity());

        ProductionCatalogCostDTO.PizzaSizeCostDTO row = new ProductionCatalogCostDTO.PizzaSizeCostDTO();
        row.setPizzaId(pizza.id());
        row.setPizzaName(pizza.name());
        row.setCategoryName(pizza.categoryName());
        row.setImageUrl(pizza.imageUrl());
        row.setAvailable(pizza.available());
        row.setSizeId(size.id());
        row.setSizeName(size.name());
        row.setRecipeMultiplier(multiplier);
        row.setSalePrice(salePrice);
        row.setDirectCost(roundedDirect);
        row.setUnitProfit(unitProfit);
        row.setProfitMargin(margin);
        row.setMaxProducibleUnits(maxProducible);
        row.setIngredients(lines);
        return row;
    }

    private ProductionCatalogCostDTO.ExtraCostDTO buildExtraCostRow(ExtraCatalogItem ext) {
        BigDecimal salePrice = ext.price() != null ? ext.price().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        BigDecimal directCost = ext.unitCost() != null ? ext.unitCost().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        BigDecimal unitProfit = CatalogItemEconomics.calculateUnitProfit(salePrice, directCost);
        BigDecimal margin = CatalogItemEconomics.calculateMarginPercent(unitProfit, salePrice);

        ProductionCatalogCostDTO.ExtraCostDTO row = new ProductionCatalogCostDTO.ExtraCostDTO();
        row.setExtraId(ext.id());
        row.setName(ext.name());
        row.setCategory(ext.category());
        row.setImageUrl(ext.imageUrl());
        row.setAvailable(ext.available());
        row.setSalePrice(salePrice);
        row.setDirectCost(directCost);
        row.setUnitProfit(unitProfit);
        row.setProfitMargin(margin);
        row.setAvailableStock(ext.stockQuantity());
        return row;
    }
}
