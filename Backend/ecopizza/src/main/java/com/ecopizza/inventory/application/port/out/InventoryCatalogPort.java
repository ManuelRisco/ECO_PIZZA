package com.ecopizza.inventory.application.port.out;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface InventoryCatalogPort {

    record IngredientStock(
            Integer id,
            String name,
            String unit,
            BigDecimal stockQuantity,
            BigDecimal minStock,
            BigDecimal unitCost,
            BigDecimal extraPortionQuantity,
            boolean available
    ) {}

    record ExtraStock(
            Integer id,
            String name,
            int stockQuantity,
            int minStock,
            BigDecimal unitCost,
            boolean available,
            boolean deleted
    ) {}

    record SizeStock(
            Integer id,
            String name,
            int stockQuantity,
            int minStock,
            BigDecimal recipeMultiplier
    ) {}

    record PizzaSnapshot(
            Integer id,
            String name,
            boolean available,
            boolean deleted
    ) {}

    record RecipeIngredientLine(
            Integer ingredientId,
            BigDecimal quantity
    ) {}

    List<IngredientStock> findActiveIngredients();

    List<IngredientStock> findAllIngredients();

    Optional<IngredientStock> findIngredientById(Integer id);

    Optional<IngredientStock> findIngredientByIdWithLock(Integer id);

    void updateIngredientStock(Integer id, BigDecimal newStock, BigDecimal optionalUnitCost, BigDecimal optionalMinStock);

    List<ExtraStock> findActiveExtrasOrdered();

    List<ExtraStock> findAllExtras();

    Optional<ExtraStock> findExtraById(Integer id);

    Optional<ExtraStock> findExtraByIdWithLock(Integer id);

    void updateExtraStock(Integer id, int newStock, BigDecimal optionalUnitCost, Integer optionalMinStock);

    List<SizeStock> findActiveSizes();

    List<SizeStock> findAllSizes();

    Optional<SizeStock> findSizeById(Integer id);

    Optional<SizeStock> findSizeByIdWithLock(Integer id);

    Optional<SizeStock> findFirstActiveDefaultSize();

    void updateSizeStock(Integer id, int newStock, Integer optionalMinStock);

    List<PizzaSnapshot> findAllPizzas();

    Optional<PizzaSnapshot> findPizzaById(Integer id);

    List<RecipeIngredientLine> findPizzaRecipe(Integer pizzaId);
}
