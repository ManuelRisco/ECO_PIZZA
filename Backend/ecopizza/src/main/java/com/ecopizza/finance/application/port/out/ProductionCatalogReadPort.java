package com.ecopizza.finance.application.port.out;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface ProductionCatalogReadPort {

    List<PizzaCatalogItem> findActivePizzas();

    Optional<PizzaCatalogItem> findPizzaById(Integer pizzaId);

    List<SizeCatalogItem> findActiveSizes();

    Optional<SizeCatalogItem> findSizeById(Integer sizeId);

    List<ExtraCatalogItem> findActiveExtrasOrdered();

    Optional<ExtraCatalogItem> findExtraById(Integer extraId);

    List<IngredientCatalogItem> findActiveIngredients();

    List<IngredientCatalogItem> findAllIngredients();

    List<PizzaRecipeItemSnapshot> findAllRecipes();

    List<PizzaRecipeItemSnapshot> findRecipeByPizzaId(Integer pizzaId);

    record PizzaCatalogItem(
            Integer id,
            String name,
            String categoryName,
            String imageUrl,
            BigDecimal price,
            boolean available
    ) {}

    record SizeCatalogItem(
            Integer id,
            String name,
            BigDecimal extraCost,
            BigDecimal recipeMultiplier,
            int stockQuantity,
            Integer displayOrder
    ) {}

    record ExtraCatalogItem(
            Integer id,
            String name,
            String category,
            String imageUrl,
            BigDecimal price,
            BigDecimal unitCost,
            int stockQuantity,
            boolean available
    ) {}

    record IngredientCatalogItem(
            Integer id,
            String name,
            String unit,
            BigDecimal stockQuantity,
            BigDecimal unitCost,
            BigDecimal extraPortionQuantity,
            BigDecimal extraCost,
            boolean available,
            boolean deleted
    ) {}

    record PizzaRecipeItemSnapshot(
            Integer pizzaId,
            Integer ingredientId,
            BigDecimal quantity
    ) {}
}
