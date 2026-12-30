package com.ecopizza.ordering.application.dto;

import com.ecopizza.ordering.domain.model.OrderItemExtra;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
public class OrderItemExtraDTO {

    private Integer id;

    @NotNull(message = "El ID del OrderItem es obligatorio")
    private Integer orderItemId;

    @NotNull(message = "El ID del ingrediente es obligatorio")
    private Integer ingredientId;

    @NotBlank(message = "El nombre del ingrediente es obligatorio")
    private String ingredientName;

    @NotNull(message = "El costo extra es obligatorio")
    @DecimalMin(value = "0.0", inclusive = true, message = "El costo extra no puede ser negativo")
    private BigDecimal extraCost;

    public OrderItemExtraDTO(OrderItemExtra orderItemExtra) {
        this.id = orderItemExtra.getId();
        this.orderItemId = orderItemExtra.getOrderItemId();
        this.ingredientId = orderItemExtra.getIngredientId();
        this.ingredientName = orderItemExtra.getIngredientName();
        this.extraCost = orderItemExtra.getExtraCost();
    }
}
