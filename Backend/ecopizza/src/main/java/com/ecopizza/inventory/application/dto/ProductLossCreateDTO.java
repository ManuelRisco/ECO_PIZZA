package com.ecopizza.inventory.application.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class ProductLossCreateDTO {
    private String itemType; // "INGREDIENT", "EXTRA", "PIZZA"
    private Integer ingredientId;
    private Integer extraId;
    private Integer pizzaId;
    private Integer sizeId;
    private BigDecimal quantity;
    private String category; // "EXPIRED", "DAMAGED", "KITCHEN_ERROR", "CANCELLED_ORDER", "OTHER"
    private String reason;
    private Boolean deductStock = true;
    private LocalDateTime lossDate;
}
