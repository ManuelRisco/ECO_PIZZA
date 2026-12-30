package com.ecopizza.catalog.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

public class PizzaIngredient {

    public static final BigDecimal DEFAULT_QUANTITY = new BigDecimal("50.00");

    private PizzaIngredientId id = new PizzaIngredientId();
    private Pizza pizza;
    private Ingredient ingredient;
    private boolean isDefault = true;
    private BigDecimal quantity = DEFAULT_QUANTITY;
    private LocalDateTime createdAt = LocalDateTime.now();

    public PizzaIngredient() {
    }

    public PizzaIngredient(PizzaIngredientId id, Pizza pizza, Ingredient ingredient,
                           boolean isDefault, LocalDateTime createdAt) {
        this.id = id != null ? id : new PizzaIngredientId();
        this.pizza = pizza;
        this.ingredient = ingredient;
        this.isDefault = isDefault;
        this.createdAt = createdAt;
    }

    public PizzaIngredient(PizzaIngredientId id, Pizza pizza, Ingredient ingredient,
                           boolean isDefault, BigDecimal quantity, LocalDateTime createdAt) {
        this.id = id != null ? id : new PizzaIngredientId();
        this.pizza = pizza;
        this.ingredient = ingredient;
        this.isDefault = isDefault;
        this.quantity = quantity != null && quantity.compareTo(BigDecimal.ZERO) > 0 ? quantity : DEFAULT_QUANTITY;
        this.createdAt = createdAt != null ? createdAt : LocalDateTime.now();
    }

    public void ensurePositiveQuantity() {
        if (this.quantity == null || this.quantity.compareTo(BigDecimal.ZERO) <= 0) {
            this.quantity = DEFAULT_QUANTITY;
        }
    }

    public BigDecimal effectiveQuantity() {
        return this.quantity != null && this.quantity.compareTo(BigDecimal.ZERO) > 0
                ? this.quantity
                : DEFAULT_QUANTITY;
    }

    public BigDecimal scaledQuantity(BigDecimal sizeMultiplier) {
        BigDecimal mult = sizeMultiplier != null && sizeMultiplier.compareTo(BigDecimal.ZERO) > 0
                ? sizeMultiplier
                : BigDecimal.ONE;
        return effectiveQuantity().multiply(mult).setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal calculateLineCost(BigDecimal sizeMultiplier, BigDecimal unitCost) {
        BigDecimal cost = unitCost != null ? unitCost : BigDecimal.ZERO;
        return scaledQuantity(sizeMultiplier).multiply(cost).setScale(2, RoundingMode.HALF_UP);
    }

    public PizzaIngredientId getId() {
        return id;
    }

    public void setId(PizzaIngredientId id) {
        this.id = id;
    }

    public Pizza getPizza() {
        return pizza;
    }

    public void setPizza(Pizza pizza) {
        this.pizza = pizza;
    }

    public Ingredient getIngredient() {
        return ingredient;
    }

    public void setIngredient(Ingredient ingredient) {
        this.ingredient = ingredient;
    }

    public boolean getIsDefault() {
        return isDefault;
    }

    public void setIsDefault(boolean isDefault) {
        this.isDefault = isDefault;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public void setQuantity(BigDecimal quantity) {
        this.quantity = quantity;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
