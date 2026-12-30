package com.ecopizza.inventory.application.usecase.loss;

import com.ecopizza.inventory.application.dto.OrderLossCandidateDTO;
import com.ecopizza.inventory.application.dto.ProductLossDTO;
import com.ecopizza.inventory.application.port.in.ProductLossQueryUseCase;
import com.ecopizza.inventory.application.port.out.InventoryCatalogPort;
import com.ecopizza.inventory.application.port.out.InventoryOrderPort;
import com.ecopizza.inventory.application.port.out.InventoryUserLookupPort;
import com.ecopizza.inventory.domain.model.ProductLoss;
import com.ecopizza.inventory.domain.port.out.ProductLossRepositoryPort;
import com.ecopizza.ordering.domain.model.Order;
import com.ecopizza.ordering.domain.model.OrderItem;
import com.ecopizza.ordering.domain.model.OrderItemExtra;
import com.ecopizza.shared.domain.port.out.TransactionPort;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

public class QueryProductLossUseCaseImpl implements ProductLossQueryUseCase {

    private final ProductLossRepositoryPort productLossRepositoryPort;
    private final InventoryCatalogPort catalogPort;
    private final InventoryOrderPort orderPort;
    private final InventoryUserLookupPort userLookupPort;
    private final TransactionPort transactionPort;

    public QueryProductLossUseCaseImpl(ProductLossRepositoryPort productLossRepositoryPort,
                                       InventoryCatalogPort catalogPort,
                                       InventoryOrderPort orderPort,
                                       InventoryUserLookupPort userLookupPort,
                                       TransactionPort transactionPort) {
        this.productLossRepositoryPort = productLossRepositoryPort;
        this.catalogPort = catalogPort;
        this.orderPort = orderPort;
        this.userLookupPort = userLookupPort;
        this.transactionPort = transactionPort;
    }

    @Override
    public List<ProductLossDTO> listLosses(LocalDate startDate, LocalDate endDate, String category, String itemType) {
        return transactionPort.executeReadOnly(() -> {
            List<ProductLoss> losses;
            if (startDate != null && endDate != null) {
                losses = productLossRepositoryPort.findByLossDateBetweenOrderByLossDateDesc(
                        startDate.atStartOfDay(), endDate.atTime(LocalTime.MAX));
            } else {
                losses = productLossRepositoryPort.findAllByOrderByLossDateDesc();
            }

            Map<Integer, String> userMap = userLookupPort.findAllUserDisplayNames();

            return losses.stream()
                    .filter(l -> category == null || category.isBlank() || l.getCategory().name().equalsIgnoreCase(category))
                    .filter(l -> itemType == null || itemType.isBlank() || l.getItemType().name().equalsIgnoreCase(itemType))
                    .map(l -> {
                        ProductLossDTO dto = new ProductLossDTO(l);
                        if (l.getReportedByUserId() != null) {
                            dto.setReportedByName(userMap.getOrDefault(l.getReportedByUserId(), "Usuario #" + l.getReportedByUserId()));
                        }
                        return dto;
                    })
                    .toList();
        });
    }

    @Override
    public Map<String, Object> getLossesSummary(LocalDate startDate, LocalDate endDate) {
        List<ProductLossDTO> list = listLosses(startDate, endDate, null, null);
        BigDecimal totalLossCost = BigDecimal.ZERO;
        Map<String, BigDecimal> byCategory = new LinkedHashMap<>();
        for (ProductLoss.LossCategory cat : ProductLoss.LossCategory.values()) {
            byCategory.put(cat.name(), BigDecimal.ZERO);
        }
        Map<String, BigDecimal> byItemType = new LinkedHashMap<>();
        for (ProductLoss.ItemType type : ProductLoss.ItemType.values()) {
            byItemType.put(type.name(), BigDecimal.ZERO);
        }

        for (ProductLossDTO dto : list) {
            BigDecimal cost = dto.getTotalLossCost() != null ? dto.getTotalLossCost() : BigDecimal.ZERO;
            totalLossCost = totalLossCost.add(cost);
            if (dto.getCategory() != null) {
                byCategory.merge(dto.getCategory(), cost, BigDecimal::add);
            }
            if (dto.getItemType() != null) {
                byItemType.merge(dto.getItemType(), cost, BigDecimal::add);
            }
        }

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalCount", list.size());
        summary.put("totalLossCost", totalLossCost.setScale(2, RoundingMode.HALF_UP));
        summary.put("byCategory", byCategory);
        summary.put("byItemType", byItemType);
        return summary;
    }

    @Override
    public List<OrderLossCandidateDTO> listPullableOrders() {
        return transactionPort.executeReadOnly(() -> {
            List<Order> activeOrders = orderPort.findRecentActiveNonCancelledOrders();
            if (activeOrders.isEmpty()) {
                return List.of();
            }

            Set<Integer> ordersWithLosses = productLossRepositoryPort.findAll().stream()
                    .map(ProductLoss::getOrderId)
                    .filter(id -> id != null)
                    .collect(Collectors.toCollection(HashSet::new));

            Map<Integer, InventoryUserLookupPort.CustomerContact> userMap = userLookupPort.findAllCustomerContacts();
            Map<Integer, InventoryCatalogPort.PizzaSnapshot> pizzaMap = catalogPort.findAllPizzas().stream()
                    .collect(Collectors.toMap(InventoryCatalogPort.PizzaSnapshot::id, Function.identity(), (a, b) -> a));
            Map<Integer, InventoryCatalogPort.ExtraStock> extraMap = catalogPort.findAllExtras().stream()
                    .collect(Collectors.toMap(InventoryCatalogPort.ExtraStock::id, Function.identity(), (a, b) -> a));
            Map<Integer, InventoryCatalogPort.SizeStock> sizeMap = catalogPort.findAllSizes().stream()
                    .collect(Collectors.toMap(InventoryCatalogPort.SizeStock::id, Function.identity(), (a, b) -> a));

            List<OrderLossCandidateDTO> candidates = new ArrayList<>();
            for (Order order : activeOrders) {
                if (order.getId() == null || ordersWithLosses.contains(order.getId())) {
                    continue;
                }
                List<OrderItem> items = orderPort.findOrderItems(order.getId());
                if (items == null || items.isEmpty()) {
                    continue;
                }

                OrderLossCandidateDTO dto = new OrderLossCandidateDTO();
                dto.setOrderId(order.getId());
                dto.setStatus(order.getStatus() != null ? order.getStatus().name() : null);
                dto.setDeliveryType(order.getDeliveryType() != null ? order.getDeliveryType().name() : null);
                dto.setStockSettled(order.getStockSettled() != null ? order.getStockSettled() : "DEDUCTED");
                dto.setTotal(order.getTotal() != null ? order.getTotal() : BigDecimal.ZERO);
                dto.setNotes(order.getNotes());
                dto.setCreatedAt(order.getCreatedAt());

                InventoryUserLookupPort.CustomerContact user = order.getUserId() != null ? userMap.get(order.getUserId()) : null;
                if (user != null) {
                    dto.setCustomerName(user.displayName());
                    dto.setCustomerEmail(user.email());
                } else {
                    dto.setCustomerName("Cliente #" + order.getUserId());
                }

                List<OrderLossCandidateDTO.OrderLossCandidateItemDTO> itemDtos = new ArrayList<>();
                for (OrderItem item : items) {
                    OrderLossCandidateDTO.OrderLossCandidateItemDTO itemDto = new OrderLossCandidateDTO.OrderLossCandidateItemDTO();
                    int qty = item.getQuantity() != null && item.getQuantity() > 0 ? item.getQuantity() : 1;
                    boolean isExtra = item.isExtra();

                    itemDto.setOrderItemId(item.getId());
                    itemDto.setItemType(isExtra ? "EXTRA" : "PIZZA");
                    itemDto.setPizzaId(item.getPizzaId());
                    itemDto.setExtraId(item.getExtraId());
                    itemDto.setSizeId(item.getSizeId());
                    itemDto.setQuantity(qty);
                    itemDto.setUnitPrice(item.getUnitPrice() != null ? item.getUnitPrice() : BigDecimal.ZERO);
                    itemDto.setLineTotal(item.getLineTotal() != null ? item.getLineTotal() : BigDecimal.ZERO);

                    List<OrderItemExtra> itemExtras = !isExtra && item.getId() != null
                            ? orderPort.findOrderItemExtras(item.getId())
                            : List.of();
                    itemDto.setExtras(itemExtras.stream()
                            .map(OrderItemExtra::getIngredientName)
                            .filter(n -> n != null && !n.isBlank())
                            .toList());

                    if (isExtra) {
                        InventoryCatalogPort.ExtraStock ext = extraMap.get(item.getExtraId());
                        itemDto.setItemName(ext != null ? ext.name() : "Extra #" + item.getExtraId());
                    } else {
                        InventoryCatalogPort.PizzaSnapshot piz = item.getPizzaId() != null ? pizzaMap.get(item.getPizzaId()) : null;
                        InventoryCatalogPort.SizeStock sz = item.getSizeId() != null ? sizeMap.get(item.getSizeId()) : null;
                        String pName = piz != null ? piz.name() : "Pizza #" + item.getPizzaId();
                        itemDto.setItemName(sz != null ? pName + " (" + sz.name() + ")" : pName);
                    }

                    BigDecimal resolvedUnitCost = resolveOrderItemUnitCost(item, itemExtras);
                    BigDecimal resolvedLineCost = resolvedUnitCost.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP);
                    itemDto.setUnitCost(resolvedUnitCost.setScale(4, RoundingMode.HALF_UP));
                    itemDto.setLineCost(resolvedLineCost);

                    itemDtos.add(itemDto);
                }

                dto.setItems(itemDtos);
                candidates.add(dto);
            }
            return candidates;
        });
    }

    ProductLossDTO enrichLoss(ProductLoss loss) {
        ProductLossDTO dto = new ProductLossDTO(loss);
        if (loss.getReportedByUserId() != null) {
            userLookupPort.findUserDisplayName(loss.getReportedByUserId()).ifPresent(dto::setReportedByName);
        }
        return dto;
    }

    BigDecimal resolveOrderItemUnitCost(OrderItem item, List<OrderItemExtra> itemExtras) {
        if (item.getUnitCost() != null && item.getUnitCost().compareTo(BigDecimal.ZERO) > 0) {
            return item.getUnitCost();
        }
        if (item.isExtra()) {
            return catalogPort.findExtraById(item.getExtraId())
                    .map(InventoryCatalogPort.ExtraStock::unitCost)
                    .orElse(BigDecimal.ZERO);
        }
        if (item.getPizzaId() != null) {
            BigDecimal multiplier = BigDecimal.ONE;
            if (item.getSizeId() != null) {
                multiplier = catalogPort.findSizeById(item.getSizeId())
                        .map(InventoryCatalogPort.SizeStock::recipeMultiplier)
                        .filter(m -> m != null && m.compareTo(BigDecimal.ZERO) > 0)
                        .orElse(BigDecimal.ONE);
            }
            BigDecimal cost = BigDecimal.ZERO;
            for (InventoryCatalogPort.RecipeIngredientLine pi : catalogPort.findPizzaRecipe(item.getPizzaId())) {
                if (pi.ingredientId() == null) continue;
                InventoryCatalogPort.IngredientStock ing = catalogPort.findIngredientById(pi.ingredientId()).orElse(null);
                if (ing == null) continue;
                BigDecimal perPizza = (pi.quantity() != null ? pi.quantity() : new BigDecimal("50.00")).multiply(multiplier);
                BigDecimal uCost = ing.unitCost() != null ? ing.unitCost() : BigDecimal.ZERO;
                cost = cost.add(perPizza.multiply(uCost));
            }
            if (itemExtras != null) {
                for (OrderItemExtra oie : itemExtras) {
                    if (oie.getIngredientId() == null) continue;
                    InventoryCatalogPort.IngredientStock ing = catalogPort.findIngredientById(oie.getIngredientId()).orElse(null);
                    if (ing == null) continue;
                    BigDecimal portion = ing.extraPortionQuantity() != null
                            && ing.extraPortionQuantity().compareTo(BigDecimal.ZERO) > 0
                            ? ing.extraPortionQuantity()
                            : new BigDecimal("50.00");
                    BigDecimal uCost = ing.unitCost() != null ? ing.unitCost() : BigDecimal.ZERO;
                    cost = cost.add(portion.multiply(uCost));
                }
            }
            return cost;
        }
        return BigDecimal.ZERO;
    }
}
