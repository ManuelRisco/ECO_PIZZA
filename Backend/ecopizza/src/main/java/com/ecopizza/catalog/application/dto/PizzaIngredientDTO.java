package com.ecopizza.catalog.application.dto;

import com.ecopizza.catalog.domain.model.Ingredient;
import com.ecopizza.catalog.domain.model.PizzaIngredient;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Getter
@Setter
@NoArgsConstructor
public class PizzaIngredientDTO {
    private Integer pizzaId;
    private Integer ingredientId;
    private String ingredientName;
    private String unit;
    private BigDecimal unitCost;
    private BigDecimal stockQuantity;

    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    private boolean isDefault = true;

    private BigDecimal quantity;
    private BigDecimal lineCost;

    public PizzaIngredientDTO(Integer pizzaId, Integer ingredientId, boolean isDefault) {
        this.pizzaId = pizzaId;
        this.ingredientId = ingredientId;
        this.isDefault = isDefault;
    }

    public PizzaIngredientDTO(PizzaIngredient pi) {
        this.pizzaId = pi.getId() != null ? pi.getId().getPizzaId() : (pi.getPizza() != null ? pi.getPizza().getId() : null);
        this.ingredientId = pi.getId() != null ? pi.getId().getIngredientId() : (pi.getIngredient() != null ? pi.getIngredient().getId() : null);
        this.isDefault = pi.getIsDefault();
        this.quantity = pi.getQuantity() != null ? pi.getQuantity() : new BigDecimal("50.00");
        Ingredient ing = pi.getIngredient();
        if (ing != null) {
            this.ingredientName = ing.getName();
            this.unit = ing.getUnit() != null ? ing.getUnit() : "g";
            this.unitCost = ing.getUnitCost() != null ? ing.getUnitCost() : BigDecimal.ZERO;
            this.stockQuantity = ing.getStockQuantity() != null ? ing.getStockQuantity() : BigDecimal.ZERO;
            this.lineCost = this.quantity.multiply(this.unitCost).setScale(2, RoundingMode.HALF_UP);
        } else {
            this.unitCost = BigDecimal.ZERO;
            this.stockQuantity = BigDecimal.ZERO;
            this.lineCost = BigDecimal.ZERO;
        }
    }

    public boolean getIsDefault() {
        return isDefault;
    }

    public void setIsDefault(boolean isDefault) {
        this.isDefault = isDefault;
    }
}
