package com.ecopizza.ordering.application.usecase.checkout;

import com.ecopizza.ordering.application.dto.CheckoutRequestDTO;
import com.ecopizza.ordering.application.port.in.OrderItemExtraManagementUseCase;
import com.ecopizza.ordering.application.port.in.OrderItemManagementUseCase;
import com.ecopizza.ordering.application.port.out.OrderingCatalogPricingPort;
import com.ecopizza.ordering.domain.model.OrderItem;
import com.ecopizza.ordering.domain.model.OrderItemExtra;

import java.math.BigDecimal;

final class CheckoutItemPricingHelper {

    private final OrderingCatalogPricingPort catalogPricingPort;
    private final OrderItemManagementUseCase orderItemManagementUseCase;
    private final OrderItemExtraManagementUseCase orderItemExtraManagementUseCase;

    CheckoutItemPricingHelper(OrderingCatalogPricingPort catalogPricingPort,
                              OrderItemManagementUseCase orderItemManagementUseCase,
                              OrderItemExtraManagementUseCase orderItemExtraManagementUseCase) {
        this.catalogPricingPort = catalogPricingPort;
        this.orderItemManagementUseCase = orderItemManagementUseCase;
        this.orderItemExtraManagementUseCase = orderItemExtraManagementUseCase;
    }

    BigDecimal[] calculateItemCosts(CheckoutRequestDTO.CheckoutItemDTO itemDTO) {
        BigDecimal unitPrice = BigDecimal.ZERO;
        BigDecimal sizeExtra = BigDecimal.ZERO;
        BigDecimal extraIngredientsCost = BigDecimal.ZERO;

        if ("PIZZA".equalsIgnoreCase(itemDTO.getItemType())) {
            unitPrice = catalogPricingPort.getPizzaBasePrice(itemDTO.getPizzaId());
            if (itemDTO.getSizeId() != null) {
                sizeExtra = catalogPricingPort.getSizeExtraCost(itemDTO.getSizeId());
            }
        } else if ("EXTRA".equalsIgnoreCase(itemDTO.getItemType())) {
            unitPrice = catalogPricingPort.getExtraPrice(itemDTO.getExtraId());
        }

        if (itemDTO.getExtraIngredientIds() != null && !itemDTO.getExtraIngredientIds().isEmpty()) {
            for (Integer ingId : itemDTO.getExtraIngredientIds()) {
                extraIngredientsCost = extraIngredientsCost.add(
                        catalogPricingPort.findIngredientSnapshot(ingId)
                                .map(OrderingCatalogPricingPort.ExtraIngredientSnapshot::extraCost)
                                .orElse(BigDecimal.ZERO));
            }
        }
        return new BigDecimal[]{unitPrice, sizeExtra, extraIngredientsCost};
    }

    OrderItem persistOrderItemAndExtras(Integer orderId,
                                        CheckoutRequestDTO.CheckoutItemDTO itemDTO,
                                        BigDecimal totalUnitPrice,
                                        BigDecimal sizeExtra,
                                        BigDecimal lineTotal,
                                        BigDecimal directUnitCost,
                                        BigDecimal directLineCost) {
        OrderItem item = new OrderItem();
        item.setOrderId(orderId);
        item.setItemType(itemDTO.getItemType().toUpperCase());
        item.setQuantity(itemDTO.getQuantity());
        item.setUnitPrice(totalUnitPrice);
        item.setSizeExtra(sizeExtra);
        item.setLineTotal(lineTotal);
        item.setUnitCost(directUnitCost);
        item.setLineCost(directLineCost);

        if ("PIZZA".equalsIgnoreCase(itemDTO.getItemType())) {
            item.setPizzaId(itemDTO.getPizzaId());
            item.setSizeId(itemDTO.getSizeId());
        } else if ("EXTRA".equalsIgnoreCase(itemDTO.getItemType())) {
            item.setExtraId(itemDTO.getExtraId());
        }

        OrderItem savedItem = orderItemManagementUseCase.crearOrderItem(item);
        if (itemDTO.getExtraIngredientIds() != null && !itemDTO.getExtraIngredientIds().isEmpty()) {
            for (Integer ingId : itemDTO.getExtraIngredientIds()) {
                catalogPricingPort.findIngredientSnapshot(ingId).ifPresent(snapshot -> {
                    OrderItemExtra extra = new OrderItemExtra();
                    extra.setOrderItemId(savedItem.getId());
                    extra.setIngredientId(snapshot.id());
                    extra.setIngredientName(snapshot.name());
                    extra.setExtraCost(snapshot.extraCost() != null ? snapshot.extraCost() : BigDecimal.ZERO);
                    orderItemExtraManagementUseCase.crearOrderItemExtra(extra);
                });
            }
        }
        return savedItem;
    }
}
