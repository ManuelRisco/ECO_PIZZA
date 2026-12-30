package com.ecopizza.inventory.application.usecase.stock;

import com.ecopizza.inventory.application.port.out.InventoryCatalogPort;
import com.ecopizza.inventory.domain.model.StockMovement;
import com.ecopizza.inventory.domain.port.out.StockMovementRepositoryPort;
import com.ecopizza.ordering.application.dto.CheckoutRequestDTO;
import com.ecopizza.shared.domain.port.out.TransactionPort;
import com.ecopizza.shared.exception.InsufficientStockException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DeductOrderStockHandler {

    private final InventoryCatalogPort catalogPort;
    private final StockMovementRepositoryPort stockMovementRepositoryPort;
    private final CatalogCacheEvictionSupport cacheEvictionSupport;
    private final TransactionPort transactionPort;

    public DeductOrderStockHandler(InventoryCatalogPort catalogPort,
                                   StockMovementRepositoryPort stockMovementRepositoryPort,
                                   CatalogCacheEvictionSupport cacheEvictionSupport,
                                   TransactionPort transactionPort) {
        this.catalogPort = catalogPort;
        this.stockMovementRepositoryPort = stockMovementRepositoryPort;
        this.cacheEvictionSupport = cacheEvictionSupport;
        this.transactionPort = transactionPort;
    }

    public List<BigDecimal> deductCheckoutStockAndCalculateUnitCosts(
            List<CheckoutRequestDTO.CheckoutItemDTO> items,
            Integer orderId,
            Integer userId) {
        List<BigDecimal> unitCosts = new ArrayList<>();
        if (items == null || items.isEmpty()) {
            return unitCosts;
        }

        List<BigDecimal> calculated = transactionPort.executeInTransaction(() -> {
            Map<Integer, BigDecimal> requiredIngredients = new LinkedHashMap<>();
            Map<Integer, Integer> requiredExtras = new LinkedHashMap<>();
            Map<Integer, Integer> requiredSizes = new LinkedHashMap<>();
            Map<Integer, InventoryCatalogPort.IngredientStock> loadedIngredients = new HashMap<>();
            Map<Integer, InventoryCatalogPort.ExtraStock> loadedExtras = new HashMap<>();
            Map<Integer, InventoryCatalogPort.SizeStock> loadedSizes = new HashMap<>();

            for (CheckoutRequestDTO.CheckoutItemDTO item : items) {
                if (item.getQuantity() == null || item.getQuantity() <= 0) {
                    throw new IllegalArgumentException("Cantidad inv\u00e1lida. Debe ser mayor a cero.");
                }
                int qty = item.getQuantity();
                BigDecimal qtyDec = BigDecimal.valueOf(qty);

                if ("PIZZA".equalsIgnoreCase(item.getItemType())) {
                    unitCosts.add(accumulatePizzaRequirements(
                            item, qty, qtyDec, requiredIngredients, requiredSizes, loadedIngredients, loadedSizes));
                } else if ("EXTRA".equalsIgnoreCase(item.getItemType())) {
                    unitCosts.add(accumulateExtraRequirement(item, qty, requiredExtras, loadedExtras));
                } else {
                    unitCosts.add(BigDecimal.ZERO);
                }
            }

            validateStockAvailability(requiredSizes, loadedSizes, requiredIngredients, loadedIngredients, requiredExtras, loadedExtras);
            deductAndRecordSizes(requiredSizes, loadedSizes, orderId, userId);
            deductAndRecordIngredients(requiredIngredients, loadedIngredients, orderId, userId);
            deductAndRecordExtras(requiredExtras, loadedExtras, orderId, userId);
            return unitCosts;
        });

        cacheEvictionSupport.evictAndNotify();
        return calculated;
    }

    private BigDecimal accumulatePizzaRequirements(
            CheckoutRequestDTO.CheckoutItemDTO item,
            int qty,
            BigDecimal qtyDec,
            Map<Integer, BigDecimal> requiredIngredients,
            Map<Integer, Integer> requiredSizes,
            Map<Integer, InventoryCatalogPort.IngredientStock> loadedIngredients,
            Map<Integer, InventoryCatalogPort.SizeStock> loadedSizes) {

        InventoryCatalogPort.PizzaSnapshot pizza = catalogPort.findPizzaById(item.getPizzaId())
                .orElseThrow(() -> new IllegalArgumentException("Pizza no encontrada"));
        if (!pizza.available() || pizza.deleted()) {
            throw new IllegalStateException("La pizza '" + pizza.name() + "' no est\u00e1 disponible actualmente.");
        }

        BigDecimal multiplier = BigDecimal.ONE;
        if (item.getSizeId() != null) {
            InventoryCatalogPort.SizeStock size = loadedSizes.computeIfAbsent(item.getSizeId(),
                    id -> catalogPort.findSizeByIdWithLock(id)
                            .orElseThrow(() -> new IllegalArgumentException("Tama\u00f1o no encontrado")));
            if (size.recipeMultiplier() != null && size.recipeMultiplier().compareTo(BigDecimal.ZERO) > 0) {
                multiplier = size.recipeMultiplier();
            }
            requiredSizes.merge(size.id(), qty, Integer::sum);
        } else {
            InventoryCatalogPort.SizeStock defaultSize = loadedSizes.computeIfAbsent(-1,
                    k -> catalogPort.findFirstActiveDefaultSize().orElse(null));
            if (defaultSize != null) {
                loadedSizes.put(defaultSize.id(), defaultSize);
                requiredSizes.merge(defaultSize.id(), qty, Integer::sum);
            }
        }

        BigDecimal unitDirectCost = BigDecimal.ZERO;
        for (InventoryCatalogPort.RecipeIngredientLine line : catalogPort.findPizzaRecipe(pizza.id())) {
            if (line.ingredientId() == null) {
                continue;
            }
            InventoryCatalogPort.IngredientStock ing = loadLockedIngredient(
                    loadedIngredients, line.ingredientId(), "Ingrediente de receta no encontrado");
            BigDecimal perPizzaQty = (line.quantity() != null ? line.quantity() : new BigDecimal("50.00"))
                    .multiply(multiplier);
            requiredIngredients.merge(line.ingredientId(), perPizzaQty.multiply(qtyDec), BigDecimal::add);

            BigDecimal ingCost = ing.unitCost() != null ? ing.unitCost() : BigDecimal.ZERO;
            unitDirectCost = unitDirectCost.add(perPizzaQty.multiply(ingCost));
        }

        if (item.getExtraIngredientIds() != null && !item.getExtraIngredientIds().isEmpty()) {
            for (Integer extraIngId : item.getExtraIngredientIds()) {
                InventoryCatalogPort.IngredientStock ing = loadLockedIngredient(
                        loadedIngredients, extraIngId, "Topping extra no encontrado");
                BigDecimal portion = ing.extraPortionQuantity() != null
                        && ing.extraPortionQuantity().compareTo(BigDecimal.ZERO) > 0
                                ? ing.extraPortionQuantity()
                                : new BigDecimal("50.00");
                requiredIngredients.merge(extraIngId, portion.multiply(qtyDec), BigDecimal::add);

                BigDecimal ingCost = ing.unitCost() != null ? ing.unitCost() : BigDecimal.ZERO;
                unitDirectCost = unitDirectCost.add(portion.multiply(ingCost));
            }
        }

        return unitDirectCost.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal accumulateExtraRequirement(
            CheckoutRequestDTO.CheckoutItemDTO item,
            int qty,
            Map<Integer, Integer> requiredExtras,
            Map<Integer, InventoryCatalogPort.ExtraStock> loadedExtras) {

        InventoryCatalogPort.ExtraStock extra = loadedExtras.computeIfAbsent(item.getExtraId(),
                id -> catalogPort.findExtraByIdWithLock(id)
                        .orElseThrow(() -> new IllegalArgumentException("Extra no encontrado")));
        if (!extra.available() || extra.deleted()) {
            throw new IllegalStateException("El producto '" + extra.name() + "' no est\u00e1 disponible.");
        }
        requiredExtras.merge(extra.id(), qty, Integer::sum);
        BigDecimal extUnitCost = extra.unitCost() != null ? extra.unitCost() : BigDecimal.ZERO;
        return extUnitCost.setScale(2, RoundingMode.HALF_UP);
    }

    private InventoryCatalogPort.IngredientStock loadLockedIngredient(
            Map<Integer, InventoryCatalogPort.IngredientStock> loaded,
            Integer ingId,
            String notFoundMsg) {
        return loaded.computeIfAbsent(ingId, id -> catalogPort.findIngredientByIdWithLock(id)
                .orElseThrow(() -> new IllegalArgumentException(notFoundMsg)));
    }

    private void validateStockAvailability(
            Map<Integer, Integer> requiredSizes, Map<Integer, InventoryCatalogPort.SizeStock> loadedSizes,
            Map<Integer, BigDecimal> requiredIngredients, Map<Integer, InventoryCatalogPort.IngredientStock> loadedIngredients,
            Map<Integer, Integer> requiredExtras, Map<Integer, InventoryCatalogPort.ExtraStock> loadedExtras) {

        for (Map.Entry<Integer, Integer> entry : requiredSizes.entrySet()) {
            InventoryCatalogPort.SizeStock sz = loadedSizes.get(entry.getKey());
            if (sz.stockQuantity() < entry.getValue()) {
                throw new InsufficientStockException(String.format(
                        "Stock insuficiente de masa para el tama\u00f1o '%s': disponible %d masas, solicitado %d.",
                        sz.name(), sz.stockQuantity(), entry.getValue()));
            }
        }

        for (Map.Entry<Integer, BigDecimal> entry : requiredIngredients.entrySet()) {
            InventoryCatalogPort.IngredientStock ing = loadedIngredients.get(entry.getKey());
            BigDecimal available = ing.stockQuantity() != null ? ing.stockQuantity() : BigDecimal.ZERO;
            BigDecimal needed = entry.getValue().setScale(2, RoundingMode.HALF_UP);
            if (!ing.available() || available.compareTo(needed) < 0) {
                throw new InsufficientStockException(String.format(
                        "Stock insuficiente del insumo '%s': disponible %.2f %s, requerido %.2f %s.",
                        ing.name(), available, ing.unit(), needed, ing.unit()));
            }
        }

        for (Map.Entry<Integer, Integer> entry : requiredExtras.entrySet()) {
            InventoryCatalogPort.ExtraStock extra = loadedExtras.get(entry.getKey());
            if (extra.stockQuantity() < entry.getValue()) {
                throw new InsufficientStockException(String.format(
                        "Stock insuficiente para '%s': disponible %d und, solicitado %d und.",
                        extra.name(), extra.stockQuantity(), entry.getValue()));
            }
        }
    }

    private void deductAndRecordSizes(Map<Integer, Integer> requiredSizes,
                                      Map<Integer, InventoryCatalogPort.SizeStock> loadedSizes,
                                      Integer orderId, Integer userId) {
        for (Map.Entry<Integer, Integer> entry : requiredSizes.entrySet()) {
            InventoryCatalogPort.SizeStock sz = loadedSizes.get(entry.getKey());
            int prev = sz.stockQuantity();
            int deduct = entry.getValue();
            int next = prev - deduct;
            if (next < 0) {
                throw new InsufficientStockException(String.format(
                        "Stock insuficiente de masa para el tama\u00f1o '%s': disponible %d masas, solicitado %d.",
                        sz.name(), prev, deduct));
            }
            catalogPort.updateSizeStock(sz.id(), next, null);
            stockMovementRepositoryPort.save(StockMovement.sale(
                    StockMovement.ItemType.SIZE, null, null, sz.id(),
                    BigDecimal.valueOf(-deduct), BigDecimal.valueOf(prev), BigDecimal.valueOf(next),
                    BigDecimal.ZERO, BigDecimal.ZERO,
                    orderId, "Consumo de masa para venta pedido #" + orderId, userId));
        }
    }

    private void deductAndRecordIngredients(Map<Integer, BigDecimal> requiredIngredients,
                                            Map<Integer, InventoryCatalogPort.IngredientStock> loadedIngredients,
                                            Integer orderId, Integer userId) {
        for (Map.Entry<Integer, BigDecimal> entry : requiredIngredients.entrySet()) {
            InventoryCatalogPort.IngredientStock ing = loadedIngredients.get(entry.getKey());
            BigDecimal prev = ing.stockQuantity() != null ? ing.stockQuantity() : BigDecimal.ZERO;
            BigDecimal deduct = entry.getValue().setScale(2, RoundingMode.HALF_UP);
            BigDecimal next = prev.subtract(deduct).setScale(2, RoundingMode.HALF_UP);
            if (next.compareTo(BigDecimal.ZERO) < 0) {
                throw new InsufficientStockException(String.format(
                        "Stock insuficiente del insumo '%s': disponible %.2f %s, requerido %.2f %s.",
                        ing.name(), prev, ing.unit(), deduct, ing.unit()));
            }
            catalogPort.updateIngredientStock(ing.id(), next, null, null);
            BigDecimal uCost = ing.unitCost() != null ? ing.unitCost() : BigDecimal.ZERO;
            stockMovementRepositoryPort.save(StockMovement.sale(
                    StockMovement.ItemType.INGREDIENT, ing.id(), null, null,
                    deduct.negate(), prev, next, uCost, deduct.multiply(uCost).setScale(2, RoundingMode.HALF_UP),
                    orderId, "Venta pedido #" + orderId, userId));
        }
    }

    private void deductAndRecordExtras(Map<Integer, Integer> requiredExtras,
                                       Map<Integer, InventoryCatalogPort.ExtraStock> loadedExtras,
                                       Integer orderId, Integer userId) {
        for (Map.Entry<Integer, Integer> entry : requiredExtras.entrySet()) {
            InventoryCatalogPort.ExtraStock extra = loadedExtras.get(entry.getKey());
            int prev = extra.stockQuantity();
            int deduct = entry.getValue();
            int next = prev - deduct;
            if (next < 0) {
                throw new InsufficientStockException(String.format(
                        "Stock insuficiente para '%s': disponible %d und, solicitado %d und.",
                        extra.name(), prev, deduct));
            }
            catalogPort.updateExtraStock(extra.id(), next, null, null);
            BigDecimal uCost = extra.unitCost() != null ? extra.unitCost() : BigDecimal.ZERO;
            stockMovementRepositoryPort.save(StockMovement.sale(
                    StockMovement.ItemType.EXTRA, null, extra.id(), null,
                    BigDecimal.valueOf(-deduct), BigDecimal.valueOf(prev), BigDecimal.valueOf(next),
                    uCost, BigDecimal.valueOf(deduct).multiply(uCost).setScale(2, RoundingMode.HALF_UP),
                    orderId, "Venta pedido #" + orderId, userId));
        }
    }
}
