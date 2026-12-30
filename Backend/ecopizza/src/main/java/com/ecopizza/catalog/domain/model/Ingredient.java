package com.ecopizza.catalog.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

public class Ingredient {

    private Integer id;
    private String name;
    private BigDecimal extraCost = BigDecimal.ZERO;
    private boolean isAvailable = true;
    private String unit = "g";
    private BigDecimal stockQuantity = BigDecimal.ZERO;
    private BigDecimal minStock = BigDecimal.ZERO;
    private BigDecimal unitCost = BigDecimal.ZERO;
    private BigDecimal extraPortionQuantity = new BigDecimal("50.00");
    private boolean allowAsExtra = true;
    private LocalDateTime createdAt = LocalDateTime.now();
    private LocalDateTime updatedAt = LocalDateTime.now();
    private LocalDateTime deletedAt;

    public Ingredient() {
    }

    public Ingredient(Integer id, String name, BigDecimal extraCost, boolean isAvailable,
                      String unit, BigDecimal stockQuantity, BigDecimal minStock, BigDecimal unitCost,
                      BigDecimal extraPortionQuantity, boolean allowAsExtra,
                      LocalDateTime createdAt, LocalDateTime updatedAt, LocalDateTime deletedAt) {
        this.id = id;
        this.name = name;
        this.extraCost = extraCost != null ? extraCost : BigDecimal.ZERO;
        this.isAvailable = isAvailable;
        this.unit = unit != null ? unit : "g";
        this.stockQuantity = stockQuantity != null ? stockQuantity : BigDecimal.ZERO;
        this.minStock = minStock != null ? minStock : BigDecimal.ZERO;
        this.unitCost = unitCost != null ? unitCost : BigDecimal.ZERO;
        this.extraPortionQuantity = extraPortionQuantity != null ? extraPortionQuantity : new BigDecimal("50.00");
        this.allowAsExtra = allowAsExtra;
        this.createdAt = createdAt != null ? createdAt : LocalDateTime.now();
        this.updatedAt = updatedAt != null ? updatedAt : LocalDateTime.now();
        this.deletedAt = deletedAt;
    }

    public void validateName() {
        if (this.name == null || this.name.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre del ingrediente es obligatorio.");
        }
    }

    public void initializeDefaults() {
        if (this.unit == null || this.unit.isBlank()) {
            this.unit = "g";
        }
        if (this.stockQuantity == null) {
            this.stockQuantity = BigDecimal.ZERO;
        }
        if (this.minStock == null) {
            this.minStock = BigDecimal.ZERO;
        }
        if (this.unitCost == null) {
            this.unitCost = BigDecimal.ZERO;
        }
        if (this.extraPortionQuantity == null) {
            this.extraPortionQuantity = new BigDecimal("50.00");
        }
        if (this.extraCost == null) {
            this.extraCost = BigDecimal.ZERO;
        }
    }

    public void reactivateFrom(Ingredient incoming) {
        this.deletedAt = null;
        this.isAvailable = true;
        if (incoming.getUnit() != null) this.unit = incoming.getUnit();
        if (incoming.getStockQuantity() != null) this.stockQuantity = incoming.getStockQuantity();
        if (incoming.getMinStock() != null) this.minStock = incoming.getMinStock();
        if (incoming.getUnitCost() != null) this.unitCost = incoming.getUnitCost();
        if (incoming.getExtraPortionQuantity() != null) this.extraPortionQuantity = incoming.getExtraPortionQuantity();
        if (incoming.getExtraCost() != null) this.extraCost = incoming.getExtraCost();
        this.allowAsExtra = incoming.isAllowAsExtra();
        this.updatedAt = LocalDateTime.now();
    }

    public void softDelete() {
        this.deletedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    public void restore() {
        this.deletedAt = null;
        this.isAvailable = true;
        this.updatedAt = LocalDateTime.now();
    }

    public void updateStock(BigDecimal newStock, BigDecimal optionalUnitCost, BigDecimal optionalMinStock) {
        this.stockQuantity = newStock;
        if (optionalUnitCost != null) {
            this.unitCost = optionalUnitCost;
        }
        if (optionalMinStock != null) {
            this.minStock = optionalMinStock;
        }
        this.updatedAt = LocalDateTime.now();
    }

    public boolean canBeOrderedAsExtra() {
        if (!this.isAvailable || !this.allowAsExtra || this.deletedAt != null) {
            return false;
        }
        BigDecimal stock = this.stockQuantity != null ? this.stockQuantity : BigDecimal.ZERO;
        BigDecimal minPortion = this.extraPortionQuantity != null && this.extraPortionQuantity.compareTo(BigDecimal.ZERO) > 0
                ? this.extraPortionQuantity
                : BigDecimal.ONE;
        return stock.compareTo(minPortion) >= 0;
    }

    public int maxProducibleUnitsForQuantity(BigDecimal requiredQty) {
        if (!this.isAvailable || this.deletedAt != null || requiredQty == null || requiredQty.compareTo(BigDecimal.ZERO) <= 0) {
            return 0;
        }
        BigDecimal stock = this.stockQuantity != null ? this.stockQuantity : BigDecimal.ZERO;
        return Math.max(0, stock.divide(requiredQty, 0, RoundingMode.FLOOR).intValue());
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

    public boolean isAvailable() {
        return isAvailable;
    }

    public void setAvailable(boolean available) {
        isAvailable = available;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public BigDecimal getStockQuantity() {
        return stockQuantity;
    }

    public void setStockQuantity(BigDecimal stockQuantity) {
        this.stockQuantity = stockQuantity;
    }

    public BigDecimal getMinStock() {
        return minStock;
    }

    public void setMinStock(BigDecimal minStock) {
        this.minStock = minStock;
    }

    public BigDecimal getUnitCost() {
        return unitCost;
    }

    public void setUnitCost(BigDecimal unitCost) {
        this.unitCost = unitCost;
    }

    public BigDecimal getExtraPortionQuantity() {
        return extraPortionQuantity;
    }

    public void setExtraPortionQuantity(BigDecimal extraPortionQuantity) {
        this.extraPortionQuantity = extraPortionQuantity;
    }

    public boolean isAllowAsExtra() {
        return allowAsExtra;
    }

    public void setAllowAsExtra(boolean allowAsExtra) {
        this.allowAsExtra = allowAsExtra;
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
