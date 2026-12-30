package com.ecopizza.inventory.application.usecase.loss;

import com.ecopizza.billing.application.port.in.ElectronicBillingUseCase;
import com.ecopizza.inventory.application.dto.OrderLossCreateDTO;
import com.ecopizza.inventory.application.dto.ProductLossDTO;
import com.ecopizza.inventory.application.port.in.OrderStockUseCase;
import com.ecopizza.inventory.application.port.out.InventoryCatalogPort;
import com.ecopizza.inventory.application.port.out.InventoryOrderPort;
import com.ecopizza.inventory.domain.model.ProductLoss;
import com.ecopizza.inventory.domain.port.out.ProductLossRepositoryPort;
import com.ecopizza.inventory.domain.port.out.StockMovementRepositoryPort;
import com.ecopizza.notifications.application.port.in.OrderNotificationUseCase;
import com.ecopizza.ordering.domain.model.Order;
import com.ecopizza.ordering.domain.model.OrderItem;
import com.ecopizza.ordering.domain.model.OrderItemExtra;
import com.ecopizza.shared.domain.port.out.TransactionPort;
import com.ecopizza.shared.exception.BadRequestException;
import com.ecopizza.shared.exception.ResourceNotFoundException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public class ManageOrderLossHandler {

    private final ProductLossRepositoryPort productLossRepositoryPort;
    private final InventoryCatalogPort catalogPort;
    private final InventoryOrderPort orderPort;
    private final OrderLossStockReconciler stockReconciler;
    private final OrderStockUseCase orderStockUseCase;
    private final QueryProductLossUseCaseImpl queryProductLossUseCase;
    private final TransactionPort transactionPort;
    private final ElectronicBillingUseCase electronicBillingUseCase;
    private final OrderNotificationUseCase orderNotificationUseCase;

    public ManageOrderLossHandler(ProductLossRepositoryPort productLossRepositoryPort,
                                  InventoryCatalogPort catalogPort,
                                  InventoryOrderPort orderPort,
                                  StockMovementRepositoryPort stockMovementRepositoryPort,
                                  OrderStockUseCase orderStockUseCase,
                                  QueryProductLossUseCaseImpl queryProductLossUseCase,
                                  TransactionPort transactionPort,
                                  ElectronicBillingUseCase electronicBillingUseCase,
                                  OrderNotificationUseCase orderNotificationUseCase) {
        this.productLossRepositoryPort = productLossRepositoryPort;
        this.catalogPort = catalogPort;
        this.orderPort = orderPort;
        this.stockReconciler = new OrderLossStockReconciler(catalogPort, stockMovementRepositoryPort);
        this.orderStockUseCase = orderStockUseCase;
        this.queryProductLossUseCase = queryProductLossUseCase;
        this.transactionPort = transactionPort;
        this.electronicBillingUseCase = electronicBillingUseCase;
        this.orderNotificationUseCase = orderNotificationUseCase;
    }

    public List<ProductLoss> recordCancelledOrderLoss(Order order, Integer userId) {
        if (order == null || !order.isStockDeducted()) {
            return List.of();
        }
        return transactionPort.executeInTransaction(() -> {
            List<ProductLoss> created = new ArrayList<>();
            for (OrderItem item : orderPort.findOrderItems(order.getId())) {
                int qty = item.getQuantity() != null ? item.getQuantity() : 1;
                BigDecimal uCost = item.getUnitCost() != null ? item.getUnitCost() : BigDecimal.ZERO;
                BigDecimal lCost = item.getLineCost() != null && item.getLineCost().compareTo(BigDecimal.ZERO) > 0
                        ? item.getLineCost()
                        : uCost.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP);

                ProductLoss.ItemType type;
                String itemName;
                if (item.isExtra()) {
                    type = ProductLoss.ItemType.EXTRA;
                    itemName = catalogPort.findExtraById(item.getExtraId())
                            .map(InventoryCatalogPort.ExtraStock::name)
                            .orElse("Extra #" + item.getExtraId());
                } else {
                    type = ProductLoss.ItemType.PIZZA;
                    String pName = item.getPizzaId() != null
                            ? catalogPort.findPizzaById(item.getPizzaId())
                                    .map(InventoryCatalogPort.PizzaSnapshot::name)
                                    .orElse("Pizza #" + item.getPizzaId())
                            : "Pizza";
                    String sName = item.getSizeId() != null
                            ? catalogPort.findSizeById(item.getSizeId())
                                    .map(InventoryCatalogPort.SizeStock::name)
                                    .orElse(null)
                            : null;
                    itemName = sName != null ? pName + " (" + sName + ")" : pName;
                }

                ProductLoss loss = ProductLoss.forCancelledOrderItem(
                        order.getId(), type, item.getExtraId(), item.getPizzaId(), item.getSizeId(),
                        itemName, BigDecimal.valueOf(qty), uCost, lCost,
                        ProductLoss.LossCategory.CANCELLED_ORDER,
                        "Pedido #" + order.getId() + " cancelado durante preparaci\u00f3n/reparto",
                        userId, LocalDateTime.now());
                created.add(productLossRepositoryPort.save(loss));
            }
            return created;
        });
    }

    public List<ProductLossDTO> createLossesFromOrder(OrderLossCreateDTO req, Integer userId) {
        if (req == null || req.getOrderId() == null) {
            throw new BadRequestException("Debe especificar el ID del pedido.");
        }

        String baseReason = (req.getReason() != null && !req.getReason().isBlank())
                ? req.getReason().trim()
                : "Pedido #" + req.getOrderId() + " anulado desde registro de p\u00e9rdidas";

        record TxOutcome(Order updatedOrder, List<ProductLoss> savedLosses) {}
        TxOutcome outcome = transactionPort.executeInTransaction(() -> {
            Order order = orderPort.findOrderById(req.getOrderId())
                    .orElseThrow(() -> new ResourceNotFoundException("Pedido no encontrado"));

            if (order.getStatus() == Order.OrderStatus.CANCELLED) {
                throw new BadRequestException("El pedido #" + order.getId() + " ya se encuentra anulado.");
            }
            if (!productLossRepositoryPort.findByOrderId(order.getId()).isEmpty()) {
                throw new BadRequestException("El pedido #" + order.getId() + " ya tiene p\u00e9rdidas registradas.");
            }

            List<OrderItem> orderItems = orderPort.findOrderItems(order.getId());
            if (orderItems == null || orderItems.isEmpty()) {
                throw new BadRequestException("El pedido #" + order.getId() + " no tiene productos registrados.");
            }

            ProductLoss.LossCategory category = parseCategory(req.getCategory());
            Map<Integer, Integer> selectedQtyMap = resolveSelectedQuantities(req, order.getId(), orderItems);
            LocalDateTime lossDate = req.getLossDate() != null ? req.getLossDate() : LocalDateTime.now();

            boolean stockAlreadyDeducted = order.isStockDeducted();
            boolean restoreUnselected = req.getRestoreUnselectedStock() == null || req.getRestoreUnselectedStock();
            boolean deductIfPending = req.getDeductStockIfPending() == null || req.getDeductStockIfPending();

            List<ProductLoss> savedLosses = new ArrayList<>();
            Map<Integer, BigDecimal> returnIngredients = new LinkedHashMap<>();
            Map<Integer, Integer> returnExtras = new LinkedHashMap<>();
            Map<Integer, Integer> returnSizes = new LinkedHashMap<>();

            for (OrderItem item : orderItems) {
                int totalItemQty = item.getQuantity() != null && item.getQuantity() > 0 ? item.getQuantity() : 1;
                int lostQty = selectedQtyMap.getOrDefault(item.getId(), 0);
                int unselectedQty = totalItemQty - lostQty;
                boolean isExtra = item.isExtra();
                List<OrderItemExtra> itemExtras = !isExtra && item.getId() != null
                        ? orderPort.findOrderItemExtras(item.getId())
                        : List.of();

                if (lostQty > 0) {
                    BigDecimal uCost = queryProductLossUseCase.resolveOrderItemUnitCost(item, itemExtras)
                            .setScale(4, RoundingMode.HALF_UP);
                    BigDecimal totalLoss = uCost.multiply(BigDecimal.valueOf(lostQty)).setScale(2, RoundingMode.HALF_UP);

                    String itemName = isExtra
                            ? truncateName(catalogPort.findExtraById(item.getExtraId())
                                    .map(InventoryCatalogPort.ExtraStock::name)
                                    .orElse("Extra #" + item.getExtraId()))
                            : truncateName(buildPizzaItemDisplayName(item, itemExtras));

                    ProductLoss loss = ProductLoss.forCancelledOrderItem(
                            order.getId(),
                            isExtra ? ProductLoss.ItemType.EXTRA : ProductLoss.ItemType.PIZZA,
                            item.getExtraId(),
                            item.getPizzaId(),
                            item.getSizeId(),
                            itemName,
                            BigDecimal.valueOf(lostQty),
                            uCost,
                            totalLoss,
                            category,
                            baseReason,
                            userId,
                            lossDate);

                    ProductLoss saved = productLossRepositoryPort.save(loss);
                    savedLosses.add(saved);

                    if (!stockAlreadyDeducted && deductIfPending) {
                        stockReconciler.deductPendingOrderItemLossStock(item, itemExtras, lostQty, saved.getId(), saved.getItemName(), userId);
                    }
                }

                if (stockAlreadyDeducted && restoreUnselected && unselectedQty > 0) {
                    stockReconciler.accumulateItemStockForReturn(item, itemExtras, unselectedQty, returnIngredients, returnExtras, returnSizes);
                }
            }

            if (stockAlreadyDeducted && restoreUnselected
                    && (!returnIngredients.isEmpty() || !returnExtras.isEmpty() || !returnSizes.isEmpty())) {
                stockReconciler.applyPartialOrderStockReturn(order.getId(), returnIngredients, returnExtras, returnSizes, userId);
            }

            order.transitionTo(Order.OrderStatus.CANCELLED);
            order.markStockLossRecorded();
            Order updatedOrder = orderPort.saveOrder(order);
            orderPort.markOrderPaymentFailed(order.getId());
            return new TxOutcome(updatedOrder, savedLosses);
        });

        Order updatedOrder = outcome.updatedOrder();
        if (updatedOrder.requiresCreditNoteOnCancellation() && electronicBillingUseCase != null) {
            try {
                electronicBillingUseCase.emitirNotaCreditoParaPedido(updatedOrder.getId(), baseReason);
                if (orderNotificationUseCase != null) {
                    orderNotificationUseCase.sendNotaCreditoEmailForOrder(updatedOrder.getId());
                }
            } catch (Exception ignored) {
            }
        }

        orderStockUseCase.evictCatalogCaches();
        return outcome.savedLosses().stream().map(queryProductLossUseCase::enrichLoss).toList();
    }

    private ProductLoss.LossCategory parseCategory(String rawCategory) {
        if (rawCategory == null || rawCategory.isBlank()) {
            return ProductLoss.LossCategory.CANCELLED_ORDER;
        }
        try {
            return ProductLoss.LossCategory.valueOf(rawCategory.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Categor\u00eda de p\u00e9rdida inv\u00e1lida: " + rawCategory);
        }
    }

    private Map<Integer, Integer> resolveSelectedQuantities(OrderLossCreateDTO req,
                                                            Integer orderId,
                                                            List<OrderItem> orderItems) {
        Map<Integer, OrderItem> itemById = orderItems.stream()
                .collect(Collectors.toMap(OrderItem::getId, Function.identity(), (a, b) -> a, LinkedHashMap::new));
        Map<Integer, Integer> selectedQtyMap = new LinkedHashMap<>();

        if (req.getItems() == null) {
            for (OrderItem oi : orderItems) {
                int q = oi.getQuantity() != null && oi.getQuantity() > 0 ? oi.getQuantity() : 1;
                selectedQtyMap.put(oi.getId(), q);
            }
        } else {
            if (req.getItems().isEmpty()) {
                throw new BadRequestException("Debe seleccionar al menos un producto del pedido para registrar la p\u00e9rdida.");
            }
            for (OrderLossCreateDTO.OrderLossItemDTO sel : req.getItems()) {
                if (sel == null || sel.getOrderItemId() == null || sel.getQuantity() == null || sel.getQuantity() <= 0) {
                    throw new BadRequestException("Cada producto seleccionado debe indicar una cantidad v\u00e1lida mayor a 0.");
                }
                OrderItem oi = itemById.get(sel.getOrderItemId());
                if (oi == null) {
                    throw new BadRequestException("El \u00edtem #" + sel.getOrderItemId() + " no pertenece al pedido #" + orderId + ".");
                }
                int maxQty = oi.getQuantity() != null && oi.getQuantity() > 0 ? oi.getQuantity() : 1;
                int mergedQty = selectedQtyMap.getOrDefault(oi.getId(), 0) + sel.getQuantity();
                if (mergedQty > maxQty) {
                    throw new BadRequestException("La cantidad reportada supera la cantidad del pedido para el \u00edtem #" + oi.getId() + ".");
                }
                selectedQtyMap.put(oi.getId(), mergedQty);
            }
        }

        if (selectedQtyMap.isEmpty()) {
            throw new BadRequestException("Debe seleccionar al menos un producto del pedido para registrar la p\u00e9rdida.");
        }
        return selectedQtyMap;
    }

    private String buildPizzaItemDisplayName(OrderItem item, List<OrderItemExtra> itemExtras) {
        String pName = item.getPizzaId() != null
                ? catalogPort.findPizzaById(item.getPizzaId())
                        .map(InventoryCatalogPort.PizzaSnapshot::name)
                        .orElse("Pizza #" + item.getPizzaId())
                : "Pizza";
        String sName = item.getSizeId() != null
                ? catalogPort.findSizeById(item.getSizeId())
                        .map(InventoryCatalogPort.SizeStock::name)
                        .orElse(null)
                : null;
        String base = sName != null ? pName + " (" + sName + ")" : pName;
        if (itemExtras != null && !itemExtras.isEmpty()) {
            String toppings = itemExtras.stream()
                    .map(OrderItemExtra::getIngredientName)
                    .filter(n -> n != null && !n.isBlank())
                    .collect(Collectors.joining(", "));
            if (!toppings.isBlank()) {
                return base + " [+" + toppings + "]";
            }
        }
        return base;
    }

    private String truncateName(String name) {
        if (name == null) return "Producto";
        return name.length() <= 150 ? name : name.substring(0, 147) + "...";
    }
}
