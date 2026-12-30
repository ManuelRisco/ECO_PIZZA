package com.ecopizza.inventory.application.usecase.stock;

import com.ecopizza.inventory.application.port.out.InventoryCatalogPort;
import com.ecopizza.inventory.application.port.out.InventoryOrderPort;
import com.ecopizza.inventory.domain.model.StockMovement;
import com.ecopizza.inventory.domain.port.out.StockMovementRepositoryPort;
import com.ecopizza.ordering.domain.model.Order;
import com.ecopizza.ordering.domain.model.OrderItem;
import com.ecopizza.ordering.domain.model.OrderItemExtra;
import com.ecopizza.shared.domain.port.out.TransactionPort;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class RestoreOrderStockHandler {

    private final InventoryCatalogPort catalogPort;
    private final InventoryOrderPort orderPort;
    private final StockMovementRepositoryPort stockMovementRepositoryPort;
    private final CatalogCacheEvictionSupport cacheEvictionSupport;
    private final TransactionPort transactionPort;

    public RestoreOrderStockHandler(InventoryCatalogPort catalogPort,
                                    InventoryOrderPort orderPort,
                                    StockMovementRepositoryPort stockMovementRepositoryPort,
                                    CatalogCacheEvictionSupport cacheEvictionSupport,
                                    TransactionPort transactionPort) {
        this.catalogPort = catalogPort;
        this.orderPort = orderPort;
        this.stockMovementRepositoryPort = stockMovementRepositoryPort;
        this.cacheEvictionSupport = cacheEvictionSupport;
        this.transactionPort = transactionPort;
    }

    public void returnOrderStock(Order order, Integer userId) {
        if (order == null || !order.isStockDeducted()) {
            return;
        }

        transactionPort.executeInTransactionVoid(() -> {
            List<OrderItem> items = orderPort.findOrderItems(order.getId());
            Map<Integer, BigDecimal> returnIngredients = new LinkedHashMap<>();
            Map<Integer, Integer> returnExtras = new LinkedHashMap<>();
            Map<Integer, Integer> returnSizes = new LinkedHashMap<>();

            for (OrderItem item : items) {
                int qty = item.getQuantity() != null ? item.getQuantity() : 1;
                BigDecimal qtyDec = BigDecimal.valueOf(qty);

                if (item.isExtra()) {
                    returnExtras.merge(item.getExtraId(), qty, Integer::sum);
                } else if (item.isPizza()) {
                    BigDecimal multiplier = BigDecimal.ONE;
                    if (item.getSizeId() != null) {
                        returnSizes.merge(item.getSizeId(), qty, Integer::sum);
                        multiplier = catalogPort.findSizeById(item.getSizeId())
                                .map(InventoryCatalogPort.SizeStock::recipeMultiplier)
                                .filter(m -> m != null && m.compareTo(BigDecimal.ZERO) > 0)
                                .orElse(BigDecimal.ONE);
                    } else {
                        catalogPort.findFirstActiveDefaultSize()
                                .ifPresent(sz -> returnSizes.merge(sz.id(), qty, Integer::sum));
                    }

                    for (InventoryCatalogPort.RecipeIngredientLine line : catalogPort.findPizzaRecipe(item.getPizzaId())) {
                        if (line.ingredientId() == null) continue;
                        BigDecimal perPizza = (line.quantity() != null ? line.quantity() : new BigDecimal("50.00"))
                                .multiply(multiplier);
                        returnIngredients.merge(line.ingredientId(), perPizza.multiply(qtyDec), BigDecimal::add);
                    }

                    for (OrderItemExtra oie : orderPort.findOrderItemExtras(item.getId())) {
                        if (oie.getIngredientId() == null) continue;
                        BigDecimal portion = catalogPort.findIngredientById(oie.getIngredientId())
                                .map(InventoryCatalogPort.IngredientStock::extraPortionQuantity)
                                .filter(p -> p != null)
                                .orElse(new BigDecimal("50.00"));
                        returnIngredients.merge(oie.getIngredientId(), portion.multiply(qtyDec), BigDecimal::add);
                    }
                }
            }

            applyReturns(order.getId(), returnIngredients, returnExtras, returnSizes, userId);
        });

        cacheEvictionSupport.evictAndNotify();
    }

    private void applyReturns(Integer orderId,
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
                        "ORDER_CANCEL", orderId, "Devoluci\u00f3n de insumos por cancelaci\u00f3n de pedido #" + orderId, userId));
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
                        "ORDER_CANCEL", orderId, "Devoluci\u00f3n de producto por cancelaci\u00f3n de pedido #" + orderId, userId));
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
                        "ORDER_CANCEL", orderId, "Devoluci\u00f3n de masa por cancelaci\u00f3n de pedido #" + orderId, userId));
            });
        }
    }
}
