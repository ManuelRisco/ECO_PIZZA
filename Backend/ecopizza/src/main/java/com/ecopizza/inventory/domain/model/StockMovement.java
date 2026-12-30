package com.ecopizza.inventory.domain.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class StockMovement {

    private Integer id;
    private ItemType itemType;
    private Integer ingredientId;
    private Integer extraId;
    private Integer sizeId;
    private MovementType movementType;
    private BigDecimal quantity;
    private BigDecimal previousStock;
    private BigDecimal newStock;
    private BigDecimal unitCost = BigDecimal.ZERO;
    private BigDecimal totalCost = BigDecimal.ZERO;
    private String referenceType;
    private Integer referenceId;
    private String reason;
    private Integer userId;
    private LocalDateTime createdAt;

    public enum ItemType {
        INGREDIENT,
        EXTRA,
        SIZE
    }

    public enum MovementType {
        PURCHASE,
        SALE,
        LOSS,
        ADJUSTMENT,
        RETURN
    }

    public StockMovement() {
    }

    public StockMovement(Integer id, ItemType itemType, Integer ingredientId, Integer extraId, Integer sizeId,
                         MovementType movementType, BigDecimal quantity, BigDecimal previousStock,
                         BigDecimal newStock, BigDecimal unitCost, BigDecimal totalCost,
                         String referenceType, Integer referenceId, String reason, Integer userId,
                         LocalDateTime createdAt) {
        this.id = id;
        this.itemType = itemType;
        this.ingredientId = ingredientId;
        this.extraId = extraId;
        this.sizeId = sizeId;
        this.movementType = movementType;
        this.quantity = quantity;
        this.previousStock = previousStock;
        this.newStock = newStock;
        this.unitCost = unitCost != null ? unitCost : BigDecimal.ZERO;
        this.totalCost = totalCost != null ? totalCost : BigDecimal.ZERO;
        this.referenceType = referenceType;
        this.referenceId = referenceId;
        this.reason = reason;
        this.userId = userId;
        this.createdAt = createdAt;
    }

    public static StockMovement purchaseOrAdjust(MovementType movementType, String referenceType, String reason, Integer userId) {
        StockMovement sm = new StockMovement();
        sm.setMovementType(movementType);
        sm.setReferenceType(referenceType);
        sm.setReason(reason);
        sm.setUserId(userId);
        return sm;
    }

    public static StockMovement sale(ItemType itemType, Integer ingId, Integer extId, Integer sizeId,
                                     BigDecimal quantity, BigDecimal previousStock, BigDecimal newStock,
                                     BigDecimal unitCost, BigDecimal totalCost,
                                     Integer orderId, String reason, Integer userId) {
        return create(itemType, ingId, extId, sizeId, MovementType.SALE, quantity,
                previousStock, newStock, unitCost, totalCost, "ORDER", orderId, reason, userId);
    }

    public static StockMovement loss(ItemType itemType, Integer ingId, Integer extId, Integer sizeId,
                                     BigDecimal lossQtyPositive, BigDecimal previousStock, BigDecimal newStock,
                                     BigDecimal unitCost, BigDecimal totalCost,
                                     Integer lossId, String reason, Integer userId) {
        String safeReason = (reason != null && !reason.isBlank()) ? reason : "Merma de producto #" + lossId;
        return create(itemType, ingId, extId, sizeId, MovementType.LOSS, lossQtyPositive.negate(),
                previousStock, newStock, unitCost, totalCost, "LOSS", lossId, safeReason, userId);
    }

    public static StockMovement stockReturn(ItemType itemType, Integer ingId, Integer extId, Integer sizeId,
                                            BigDecimal returnedQty, BigDecimal previousStock, BigDecimal newStock,
                                            BigDecimal unitCost, BigDecimal totalCost,
                                            String referenceType, Integer referenceId, String reason, Integer userId) {
        return create(itemType, ingId, extId, sizeId, MovementType.RETURN, returnedQty,
                previousStock, newStock, unitCost, totalCost, referenceType, referenceId, reason, userId);
    }

    private static StockMovement create(ItemType itemType, Integer ingId, Integer extId, Integer sizeId,
                                        MovementType movementType, BigDecimal quantity,
                                        BigDecimal previousStock, BigDecimal newStock,
                                        BigDecimal unitCost, BigDecimal totalCost,
                                        String referenceType, Integer referenceId, String reason, Integer userId) {
        StockMovement sm = new StockMovement();
        sm.setItemType(itemType);
        sm.setIngredientId(ingId);
        sm.setExtraId(extId);
        sm.setSizeId(sizeId);
        sm.setMovementType(movementType);
        sm.setQuantity(quantity);
        sm.setPreviousStock(previousStock);
        sm.setNewStock(newStock);
        sm.setUnitCost(unitCost != null ? unitCost : BigDecimal.ZERO);
        sm.setTotalCost(totalCost != null ? totalCost : BigDecimal.ZERO);
        sm.setReferenceType(referenceType);
        sm.setReferenceId(referenceId);
        sm.setReason(reason);
        sm.setUserId(userId);
        return sm;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public ItemType getItemType() { return itemType; }
    public void setItemType(ItemType itemType) { this.itemType = itemType; }
    public Integer getIngredientId() { return ingredientId; }
    public void setIngredientId(Integer ingredientId) { this.ingredientId = ingredientId; }
    public Integer getExtraId() { return extraId; }
    public void setExtraId(Integer extraId) { this.extraId = extraId; }
    public Integer getSizeId() { return sizeId; }
    public void setSizeId(Integer sizeId) { this.sizeId = sizeId; }
    public MovementType getMovementType() { return movementType; }
    public void setMovementType(MovementType movementType) { this.movementType = movementType; }
    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
    public BigDecimal getPreviousStock() { return previousStock; }
    public void setPreviousStock(BigDecimal previousStock) { this.previousStock = previousStock; }
    public BigDecimal getNewStock() { return newStock; }
    public void setNewStock(BigDecimal newStock) { this.newStock = newStock; }
    public BigDecimal getUnitCost() { return unitCost; }
    public void setUnitCost(BigDecimal unitCost) { this.unitCost = unitCost; }
    public BigDecimal getTotalCost() { return totalCost; }
    public void setTotalCost(BigDecimal totalCost) { this.totalCost = totalCost; }
    public String getReferenceType() { return referenceType; }
    public void setReferenceType(String referenceType) { this.referenceType = referenceType; }
    public Integer getReferenceId() { return referenceId; }
    public void setReferenceId(Integer referenceId) { this.referenceId = referenceId; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public Integer getUserId() { return userId; }
    public void setUserId(Integer userId) { this.userId = userId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
