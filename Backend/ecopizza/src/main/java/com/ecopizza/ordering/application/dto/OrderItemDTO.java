package com.ecopizza.ordering.application.dto;

import com.ecopizza.ordering.domain.model.OrderItem;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
public class OrderItemDTO {
    private Integer id;

    @NotNull(message = "El ID del pedido es obligatorio")
    private Integer orderId;

    private Integer pizzaId;
    private Integer extraId;

    @NotBlank(message = "El tipo de ítem es obligatorio")
    private String itemType; // "PIZZA" o "EXTRA"

    private Integer sizeId;

    @NotNull(message = "La cantidad es obligatoria")
    @Min(value = 1, message = "La cantidad mínima es 1")
    private Integer quantity;

    private BigDecimal unitPrice;
    private BigDecimal sizeExtra;
    private BigDecimal lineTotal;

    public OrderItemDTO(OrderItem orderItem) {
        this.id = orderItem.getId();
        this.orderId = orderItem.getOrderId();
        this.pizzaId = orderItem.getPizzaId();
        this.extraId = orderItem.getExtraId();
        this.itemType = orderItem.getItemType();
        this.sizeId = orderItem.getSizeId();
        this.quantity = orderItem.getQuantity();
        this.unitPrice = orderItem.getUnitPrice();
        this.sizeExtra = orderItem.getSizeExtra();
        this.lineTotal = orderItem.getLineTotal();
    }
}
