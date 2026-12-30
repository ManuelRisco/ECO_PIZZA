package com.ecopizza.catalog.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

public class Extra {

    private Integer id;
    private String name;
    private String description;
    private String imageUrl;
    private BigDecimal price;
    private ExtraCategory category;
    private Boolean isAvailable = true;
    private Integer displayOrder = 0;
    private Integer stockQuantity = 0;
    private Integer minStock = 0;
    private BigDecimal unitCost = BigDecimal.ZERO;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;

    public enum ExtraCategory {
        BEBIDA,
        POSTRE,
        ENTRADA,
        COMPLEMENTO
    }

    public Extra() {
    }

    public Extra(String name, String description, String imageUrl, BigDecimal price, ExtraCategory category) {
        this.name = name;
        this.description = description;
        this.imageUrl = imageUrl;
        this.price = price;
        this.category = category;
    }

    public Extra(Integer id, String name, String description, String imageUrl, BigDecimal price,
                 ExtraCategory category, Boolean isAvailable, Integer displayOrder, Integer stockQuantity,
                 Integer minStock, BigDecimal unitCost, LocalDateTime createdAt, LocalDateTime updatedAt,
                 LocalDateTime deletedAt) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.imageUrl = imageUrl;
        this.price = price;
        this.category = category;
        this.isAvailable = isAvailable != null ? isAvailable : true;
        this.displayOrder = displayOrder != null ? displayOrder : 0;
        this.stockQuantity = stockQuantity != null ? stockQuantity : 0;
        this.minStock = minStock != null ? minStock : 0;
        this.unitCost = unitCost != null ? unitCost : BigDecimal.ZERO;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.deletedAt = deletedAt;
    }

    public void initializeDefaults() {
        if (this.displayOrder == null) this.displayOrder = 0;
        if (this.stockQuantity == null) this.stockQuantity = 0;
        if (this.minStock == null) this.minStock = 0;
        if (this.unitCost == null) this.unitCost = BigDecimal.ZERO;
        if (this.isAvailable == null) this.isAvailable = true;
    }

    public void changeAvailability(boolean available) {
        this.isAvailable = available;
        this.updatedAt = LocalDateTime.now();
    }

    public void toggleAvailability() {
        this.isAvailable = !Boolean.TRUE.equals(this.isAvailable);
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

    public void updateStock(int newStock, BigDecimal optionalUnitCost, Integer optionalMinStock) {
        this.stockQuantity = newStock;
        if (optionalUnitCost != null) {
            this.unitCost = optionalUnitCost;
        }
        if (optionalMinStock != null) {
            this.minStock = optionalMinStock;
        }
        this.updatedAt = LocalDateTime.now();
    }

    public boolean hasStock() {
        return (this.stockQuantity != null ? this.stockQuantity : 0) > 0;
    }

    public BigDecimal calculateProfitMarginPercent() {
        if (this.price == null || this.price.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal cost = this.unitCost != null ? this.unitCost : BigDecimal.ZERO;
        return this.price.subtract(cost)
                .multiply(new BigDecimal("100"))
                .divide(this.price, 2, RoundingMode.HALF_UP);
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

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public ExtraCategory getCategory() {
        return category;
    }

    public void setCategory(ExtraCategory category) {
        this.category = category;
    }

    public Boolean getIsAvailable() {
        return isAvailable;
    }

    public void setIsAvailable(Boolean isAvailable) {
        this.isAvailable = isAvailable;
    }

    public Integer getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(Integer displayOrder) {
        this.displayOrder = displayOrder;
    }

    public Integer getStockQuantity() {
        return stockQuantity;
    }

    public void setStockQuantity(Integer stockQuantity) {
        this.stockQuantity = stockQuantity;
    }

    public Integer getMinStock() {
        return minStock;
    }

    public void setMinStock(Integer minStock) {
        this.minStock = minStock;
    }

    public BigDecimal getUnitCost() {
        return unitCost;
    }

    public void setUnitCost(BigDecimal unitCost) {
        this.unitCost = unitCost;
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
