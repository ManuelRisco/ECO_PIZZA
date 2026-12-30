package com.ecopizza.inventory.application.usecase.loss;

import com.ecopizza.inventory.application.port.out.InventoryCatalogPort;
import com.ecopizza.inventory.domain.model.StockMovement;
import com.ecopizza.inventory.domain.port.out.StockMovementRepositoryPort;
import com.ecopizza.ordering.domain.model.OrderItem;
import com.ecopizza.ordering.domain.model.OrderItemExtra;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

class OrderLossStockReconciler {

    private final InventoryCatalogPort catalogPort;
    private final StockMovementRepositoryPort stockMovementRepositoryPort;

    OrderLossStockReconciler(InventoryCatalogPort catalogPort,
                             StockMovementRepositoryPort stockMovementRepositoryPort) {
        this.catalogPort = catalogPort;
        this.stockMovementRepositoryPort = stockMovementRepositoryPort;
    }

    void accumulateItemStockForReturn(OrderItem item,
                                      List<OrderItemExtra> itemExtras,
                                      int qtyToReturn,
                                      Map<Integer, BigDecimal> returnIngredients,
                                      Map<Integer, Integer> returnExtras,
                                      Map<Integer, Integer> returnSizes) {
        BigDecimal qtyDec = BigDecimal.valueOf(qtyToReturn);
        if (item.isExtra()) {
            returnExtras.merge(item.getExtraId(), qtyToReturn, Integer::sum);
            return;
        }
        if (item.isPizza()) {
            BigDecimal multiplier = BigDecimal.ONE;
            if (item.getSizeId() != null) {
                returnSizes.merge(item.getSizeId(), qtyToReturn, Integer::sum);
                multiplier = catalogPort.findSizeById(item.getSizeId())
                        .map(InventoryCatalogPort.SizeStock::recipeMultiplier)
                        .filter(m -> m != null && m.compareTo(BigDecimal.ZERO) > 0)
                        .orElse(BigDecimal.ONE);
            } else {
                catalogPort.findFirstActiveDefaultSize()
                        .ifPresent(sz -> returnSizes.merge(sz.id(), qtyToReturn, Integer::sum));
            }

            for (InventoryCatalogPort.RecipeIngredientLine pi : catalogPort.findPizzaRecipe(item.getPizzaId())) {
                if (pi.ingredientId() == null) continue;
                BigDecimal perPizza = (pi.quantity() != null ? pi.quantity() : new BigDecimal("50.00"))
                        .multiply(multiplier);
                returnIngredients.merge(pi.ingredientId(), perPizza.multiply(qtyDec), BigDecimal::add);
            }

            if (itemExtras != null) {
                for (OrderItemExtra oie : itemExtras) {
                    if (oie.getIngredientId() == null) continue;
                    BigDecimal portion = catalogPort.findIngredientById(oie.getIngredientId())
                            .map(InventoryCatalogPort.IngredientStock::extraPortionQuantity)
                            .filter(p -> p != null && p.compareTo(BigDecimal.ZERO) > 0)
                            .orElse(new BigDecimal("50.00"));
                    returnIngredients.merge(oie.getIngredientId(), portion.multiply(qtyDec), BigDecimal::add);
                }
            }
        }
    }

    void applyPartialOrderStockReturn(Integer orderId,
                                      Map<Integer, BigDecimal> returnIngredients,
                                      Map<Integer, Integer> returnExtras,
                                      Map<Integer, Integer> returnSizes,
                                      Integer userId) {
        for (Map.Entry<Integer, BigDecimal> entry : returnIngredients.entrySet()) {
            catalogPort.findIngredientById(entry.getKey()).ifPresent(ing -> {
                BigDecimal prev = ing.stockQuantity() != null ? ing.stockQuantity() : BigDecimal.ZERO;
                BigDecimal addQty = entry.getValue().setScale(2, RoundingMode.HALF_UP);
                BigDecimal next = prev.add(addQty).setScale(2, RoundingMode.HALF_UP);
                catalogPort.updateIngredientStock(ing.id(), next, null, null);

                BigDecimal uCost = ing.unitCost() != null ? ing.unitCost() : BigDecimal.ZERO;
                stockMovementRepositoryPort.save(StockMovement.stockReturn(
                        StockMovement.ItemType.INGREDIENT, ing.id(), null, null,
                        addQty, prev, next, uCost, addQty.multiply(uCost).setScale(2, RoundingMode.HALF_UP),
                        "ORDER_CANCEL", orderId, "Devoluci\u00f3n parcial de insumos por anulaci\u00f3n de pedido #" + orderId, userId));
            });
        }

        for (Map.Entry<Integer, Integer> entry : returnExtras.entrySet()) {
            catalogPort.findExtraById(entry.getKey()).ifPresent(ext -> {
                int prev = ext.stockQuantity();
                int addQty = entry.getValue();
                int next = prev + addQty;
                catalogPort.updateExtraStock(ext.id(), next, null, null);

                BigDecimal uCost = ext.unitCost() != null ? ext.unitCost() : BigDecimal.ZERO;
                stockMovementRepositoryPort.save(StockMovement.stockReturn(
                        StockMovement.ItemType.EXTRA, null, ext.id(), null,
                        BigDecimal.valueOf(addQty), BigDecimal.valueOf(prev), BigDecimal.valueOf(next),
                        uCost, BigDecimal.valueOf(addQty).multiply(uCost).setScale(2, RoundingMode.HALF_UP),
                        "ORDER_CANCEL", orderId, "Devoluci\u00f3n parcial de producto por anulaci\u00f3n de pedido #" + orderId, userId));
            });
        }

        for (Map.Entry<Integer, Integer> entry : returnSizes.entrySet()) {
            catalogPort.findSizeById(entry.getKey()).ifPresent(sz -> {
                int prev = sz.stockQuantity();
                int addQty = entry.getValue();
                int next = prev + addQty;
                catalogPort.updateSizeStock(sz.id(), next, null);

                stockMovementRepositoryPort.save(StockMovement.stockReturn(
                        StockMovement.ItemType.SIZE, null, null, sz.id(),
                        BigDecimal.valueOf(addQty), BigDecimal.valueOf(prev), BigDecimal.valueOf(next),
                        BigDecimal.ZERO, BigDecimal.ZERO,
                        "ORDER_CANCEL", orderId, "Devoluci\u00f3n parcial de masa por anulaci\u00f3n de pedido #" + orderId, userId));
            });
        }
    }

    void deductPendingOrderItemLossStock(OrderItem item,
                                         List<OrderItemExtra> itemExtras,
                                         int lostQty,
                                         Integer lossId,
                                         String itemName,
                                         Integer userId) {
        if (item.isExtra()) {
            catalogPort.findExtraById(item.getExtraId()).ifPresent(ext -> {
                int prev = ext.stockQuantity();
                int deduct = Math.min(prev, lostQty);
                if (deduct > 0) {
                    int next = prev - deduct;
                    catalogPort.updateExtraStock(ext.id(), next, null, null);
                    BigDecimal uCost = ext.unitCost() != null ? ext.unitCost() : BigDecimal.ZERO;
                    stockMovementRepositoryPort.save(StockMovement.loss(
                            StockMovement.ItemType.EXTRA, null, ext.id(), null,
                            BigDecimal.valueOf(deduct), BigDecimal.valueOf(prev), BigDecimal.valueOf(next),
                            uCost, BigDecimal.valueOf(deduct).multiply(uCost).setScale(2, RoundingMode.HALF_UP),
                            lossId, "Merma de pedido anulado: " + itemName, userId));
                }
            });
            return;
        }
        if (item.isPizza()) {
            BigDecimal multiplier = BigDecimal.ONE;
            InventoryCatalogPort.SizeStock size = null;
            if (item.getSizeId() != null) {
                size = catalogPort.findSizeById(item.getSizeId()).orElse(null);
                if (size != null && size.recipeMultiplier() != null && size.recipeMultiplier().compareTo(BigDecimal.ZERO) > 0) {
                    multiplier = size.recipeMultiplier();
                }
            }
            BigDecimal qtyDec = BigDecimal.valueOf(lostQty);
            Map<Integer, BigDecimal> toDeduct = new LinkedHashMap<>();
            for (InventoryCatalogPort.RecipeIngredientLine pi : catalogPort.findPizzaRecipe(item.getPizzaId())) {
                if (pi.ingredientId() == null) continue;
                BigDecimal perPizza = (pi.quantity() != null ? pi.quantity() : new BigDecimal("50.00")).multiply(multiplier);
                toDeduct.merge(pi.ingredientId(), perPizza.multiply(qtyDec), BigDecimal::add);
            }
            if (itemExtras != null) {
                for (OrderItemExtra oie : itemExtras) {
                    if (oie.getIngredientId() == null) continue;
                    BigDecimal portion = catalogPort.findIngredientById(oie.getIngredientId())
                            .map(InventoryCatalogPort.IngredientStock::extraPortionQuantity)
                            .filter(p -> p != null && p.compareTo(BigDecimal.ZERO) > 0)
                            .orElse(new BigDecimal("50.00"));
                    toDeduct.merge(oie.getIngredientId(), portion.multiply(qtyDec), BigDecimal::add);
                }
            }
            for (Map.Entry<Integer, BigDecimal> entry : toDeduct.entrySet()) {
                catalogPort.findIngredientById(entry.getKey()).ifPresent(ing -> {
                    BigDecimal prev = ing.stockQuantity() != null ? ing.stockQuantity() : BigDecimal.ZERO;
                    BigDecimal deduct = entry.getValue().setScale(2, RoundingMode.HALF_UP).min(prev);
                    if (deduct.compareTo(BigDecimal.ZERO) > 0) {
                        BigDecimal next = prev.subtract(deduct).setScale(2, RoundingMode.HALF_UP);
                        catalogPort.updateIngredientStock(ing.id(), next, null, null);
                        BigDecimal uCost = ing.unitCost() != null ? ing.unitCost() : BigDecimal.ZERO;
                        stockMovementRepositoryPort.save(StockMovement.loss(
                                StockMovement.ItemType.INGREDIENT, ing.id(), null, null,
                                deduct, prev, next, uCost, deduct.multiply(uCost).setScale(2, RoundingMode.HALF_UP),
                                lossId, "Merma de pedido anulado: " + itemName, userId));
                    }
                });
            }
            if (size != null) {
                int prevSz = size.stockQuantity();
                int deductSz = Math.min(prevSz, lostQty);
                if (deductSz > 0) {
                    int nextSz = prevSz - deductSz;
                    catalogPort.updateSizeStock(size.id(), nextSz, null);
                    stockMovementRepositoryPort.save(StockMovement.loss(
                            StockMovement.ItemType.SIZE, null, null, size.id(),
                            BigDecimal.valueOf(deductSz), BigDecimal.valueOf(prevSz), BigDecimal.valueOf(nextSz),
                            BigDecimal.ZERO, BigDecimal.ZERO, lossId, "Merma de masa por pedido anulado: " + itemName, userId));
                }
            }
        }
    }
}
