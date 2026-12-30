package com.ecopizza.ordering.domain.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class OrderItem {

    private Integer id;
    private Integer orderId;
    private Integer pizzaId;
    private Integer extraId;
    private String itemType;
    private Integer sizeId;
    private Integer quantity;
    private BigDecimal unitPrice;
    private BigDecimal sizeExtra;
    private BigDecimal lineTotal;
    private BigDecimal unitCost = BigDecimal.ZERO;
    private BigDecimal lineCost = BigDecimal.ZERO;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public OrderItem() {
    }

    public OrderItem(Integer id, Integer orderId, Integer pizzaId, Integer extraId,
                     String itemType, Integer sizeId, Integer quantity, BigDecimal unitPrice,
                     BigDecimal sizeExtra, BigDecimal lineTotal,
                     LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.orderId = orderId;
        this.pizzaId = pizzaId;
        this.extraId = extraId;
        this.itemType = itemType;
        this.sizeId = sizeId;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.sizeExtra = sizeExtra;
        this.lineTotal = lineTotal;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public OrderItem(Integer id, Integer orderId, Integer pizzaId, Integer extraId,
                     String itemType, Integer sizeId, Integer quantity, BigDecimal unitPrice,
                     BigDecimal sizeExtra, BigDecimal lineTotal, BigDecimal unitCost,
                     BigDecimal lineCost, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this(id, orderId, pizzaId, extraId, itemType, sizeId, quantity, unitPrice, sizeExtra, lineTotal, createdAt, updatedAt);
        this.unitCost = unitCost != null ? unitCost : BigDecimal.ZERO;
        this.lineCost = lineCost != null ? lineCost : BigDecimal.ZERO;
    }

    public boolean isExtra() {
        return "EXTRA".equalsIgnoreCase(this.itemType) && this.extraId != null;
    }

    public boolean isPizza() {
        return !isExtra() && this.pizzaId != null;
    }

    public void applyPricing(BigDecimal baseUnitPrice, BigDecimal resolvedSizeExtra, int qty) {
        BigDecimal safeBase = baseUnitPrice != null ? baseUnitPrice : BigDecimal.ZERO;
        BigDecimal safeExtra = resolvedSizeExtra != null ? resolvedSizeExtra : BigDecimal.ZERO;
        BigDecimal totalUnit = safeBase.add(safeExtra);
        this.sizeExtra = safeExtra;
        this.unitPrice = totalUnit;
        this.quantity = qty;
        this.lineTotal = totalUnit.multiply(BigDecimal.valueOf(Math.max(1, qty)));
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Integer getOrderId() { return orderId; }
    public void setOrderId(Integer orderId) { this.orderId = orderId; }
    public Integer getPizzaId() { return pizzaId; }
    public void setPizzaId(Integer pizzaId) { this.pizzaId = pizzaId; }
    public Integer getExtraId() { return extraId; }
    public void setExtraId(Integer extraId) { this.extraId = extraId; }
    public String getItemType() { return itemType; }
    public void setItemType(String itemType) { this.itemType = itemType; }
    public Integer getSizeId() { return sizeId; }
    public void setSizeId(Integer sizeId) { this.sizeId = sizeId; }
    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
    public BigDecimal getSizeExtra() { return sizeExtra; }
    public void setSizeExtra(BigDecimal sizeExtra) { this.sizeExtra = sizeExtra; }
    public BigDecimal getLineTotal() { return lineTotal; }
    public void setLineTotal(BigDecimal lineTotal) { this.lineTotal = lineTotal; }
    public BigDecimal getUnitCost() { return unitCost; }
    public void setUnitCost(BigDecimal unitCost) { this.unitCost = unitCost; }
    public BigDecimal getLineCost() { return lineCost; }
    public void setLineCost(BigDecimal lineCost) { this.lineCost = lineCost; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
