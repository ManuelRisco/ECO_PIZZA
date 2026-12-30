package com.ecopizza.catalog.domain.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Size {

    private Integer id;
    private String name;
    private BigDecimal extraCost;
    private BigDecimal recipeMultiplier = BigDecimal.ONE;
    private Integer stockQuantity = 0;
    private Integer minStock = 0;
    private String description;
    private Integer displayOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;

    public Size() {
    }

    public Size(Integer id, String name, BigDecimal extraCost, String description,
                Integer displayOrder, LocalDateTime createdAt, LocalDateTime updatedAt,
                LocalDateTime deletedAt) {
        this.id = id;
        this.name = name;
        this.extraCost = extraCost;
        this.description = description;
        this.displayOrder = displayOrder;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.deletedAt = deletedAt;
    }

    public Size(Integer id, String name, BigDecimal extraCost, BigDecimal recipeMultiplier,
                Integer stockQuantity, Integer minStock, String description, Integer displayOrder,
                LocalDateTime createdAt, LocalDateTime updatedAt, LocalDateTime deletedAt) {
        this.id = id;
        this.name = name;
        this.extraCost = extraCost;
        this.recipeMultiplier = recipeMultiplier != null ? recipeMultiplier : BigDecimal.ONE;
        this.stockQuantity = stockQuantity != null ? stockQuantity : 0;
        this.minStock = minStock != null ? minStock : 0;
        this.description = description;
        this.displayOrder = displayOrder;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.deletedAt = deletedAt;
    }

    public void validatePricing() {
        if (this.extraCost != null && this.extraCost.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El multiplicador de precio no puede ser negativo.");
        }
        if (this.recipeMultiplier == null || this.recipeMultiplier.compareTo(BigDecimal.ZERO) <= 0) {
            this.recipeMultiplier = BigDecimal.ONE;
        }
    }

    public BigDecimal effectiveRecipeMultiplier() {
        return this.recipeMultiplier != null && this.recipeMultiplier.compareTo(BigDecimal.ZERO) > 0
                ? this.recipeMultiplier
                : BigDecimal.ONE;
    }

    public BigDecimal effectiveExtraCost() {
        return this.extraCost != null ? this.extraCost : BigDecimal.ZERO;
    }

    public void softDelete() {
        this.deletedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    public void restore() {
        this.deletedAt = null;
        this.updatedAt = LocalDateTime.now();
    }

    public void updateStock(int newStock, Integer optionalMinStock) {
        this.stockQuantity = newStock;
        if (optionalMinStock != null) {
            this.minStock = optionalMinStock;
        }
        this.updatedAt = LocalDateTime.now();
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public BigDecimal getExtraCost() {
        return extraCost;
    }

    public void setExtraCost(BigDecimal extraCost) {
        this.extraCost = extraCost;
    }

    public BigDecimal getRecipeMultiplier() {
        return recipeMultiplier;
    }

    public void setRecipeMultiplier(BigDecimal recipeMultiplier) {
        this.recipeMultiplier = recipeMultiplier;
    }

    public Integer getStockQuantity() {
        return stockQuantity != null ? stockQuantity : 0;
    }

    public void setStockQuantity(Integer stockQuantity) {
        this.stockQuantity = stockQuantity;
    }

    public Integer getMinStock() {
        return minStock != null ? minStock : 0;
    }

    public void setMinStock(Integer minStock) {
        this.minStock = minStock;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(Integer displayOrder) {
        this.displayOrder = displayOrder;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public LocalDateTime getDeletedAt() {
        return deletedAt;
    }

    public void setDeletedAt(LocalDateTime deletedAt) {
        this.deletedAt = deletedAt;
    }
}
