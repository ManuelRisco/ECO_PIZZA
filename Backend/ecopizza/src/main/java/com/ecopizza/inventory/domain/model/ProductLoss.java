package com.ecopizza.inventory.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

public class ProductLoss {

    private Integer id;
    private ItemType itemType;
    private Integer ingredientId;
    private Integer extraId;
    private Integer pizzaId;
    private Integer sizeId;
    private Integer orderId;
    private String itemName;
    private String unit = "und";
    private BigDecimal quantity;
    private BigDecimal unitCost = BigDecimal.ZERO;
    private BigDecimal totalLossCost = BigDecimal.ZERO;
    private LossCategory category;
    private String reason;
    private Integer reportedByUserId;
    private LocalDateTime lossDate;
    private LocalDateTime createdAt;

    public enum ItemType {
        INGREDIENT,
        EXTRA,
        PIZZA,
        SIZE
    }

    public enum LossCategory {
        EXPIRED,
        DAMAGED,
        KITCHEN_ERROR,
        CANCELLED_ORDER,
        OTHER
    }

    public ProductLoss() {
    }

    public ProductLoss(Integer id, ItemType itemType, Integer ingredientId, Integer extraId,
                       Integer pizzaId, Integer sizeId, Integer orderId, String itemName, String unit,
                       BigDecimal quantity, BigDecimal unitCost, BigDecimal totalLossCost,
                       LossCategory category, String reason, Integer reportedByUserId,
                       LocalDateTime lossDate, LocalDateTime createdAt) {
        this.id = id;
        this.itemType = itemType;
        this.ingredientId = ingredientId;
        this.extraId = extraId;
        this.pizzaId = pizzaId;
        this.sizeId = sizeId;
        this.orderId = orderId;
        this.itemName = itemName;
        this.unit = (unit != null && !unit.isBlank()) ? unit : "und";
        this.quantity = quantity;
        this.unitCost = unitCost != null ? unitCost : BigDecimal.ZERO;
        this.totalLossCost = totalLossCost != null ? totalLossCost : BigDecimal.ZERO;
        this.category = category;
        this.reason = reason;
        this.reportedByUserId = reportedByUserId;
        this.lossDate = lossDate;
        this.createdAt = createdAt;
    }

    public void updateMetadata(String rawCategory, String newReason, LocalDateTime newLossDate) {
        if (rawCategory != null && !rawCategory.isBlank()) {
            this.category = LossCategory.valueOf(rawCategory.toUpperCase());
        }
        if (newReason != null) {
            this.reason = newReason.trim();
        }
        if (newLossDate != null) {
            this.lossDate = newLossDate;
        }
    }

    public boolean canRevertManualStock() {
        return this.orderId == null;
    }

    public static ProductLoss forCancelledOrderItem(Integer orderId, ItemType itemType, Integer extraId,
                                                    Integer pizzaId, Integer sizeId, String itemName,
                                                    BigDecimal quantity, BigDecimal unitCost, BigDecimal totalLossCost,
                                                    LossCategory category, String reason, Integer userId,
                                                    LocalDateTime lossDate) {
        ProductLoss loss = new ProductLoss();
        loss.setOrderId(orderId);
        loss.setItemType(itemType);
        loss.setExtraId(extraId);
        loss.setPizzaId(pizzaId);
        loss.setSizeId(sizeId);
        loss.setItemName(itemName);
        loss.setUnit("und");
        loss.setQuantity(quantity);
        loss.setUnitCost(unitCost != null ? unitCost : BigDecimal.ZERO);
        loss.setTotalLossCost(totalLossCost != null
                ? totalLossCost
                : loss.getUnitCost().multiply(quantity).setScale(2, RoundingMode.HALF_UP));
        loss.setCategory(category);
        loss.setReason(reason);
        loss.setReportedByUserId(userId);
        loss.setLossDate(lossDate != null ? lossDate : LocalDateTime.now());
        return loss;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public ItemType getItemType() { return itemType; }
    public void setItemType(ItemType itemType) { this.itemType = itemType; }
    public Integer getIngredientId() { return ingredientId; }
    public void setIngredientId(Integer ingredientId) { this.ingredientId = ingredientId; }
    public Integer getExtraId() { return extraId; }
    public void setExtraId(Integer extraId) { this.extraId = extraId; }
    public Integer getPizzaId() { return pizzaId; }
    public void setPizzaId(Integer pizzaId) { this.pizzaId = pizzaId; }
    public Integer getSizeId() { return sizeId; }
    public void setSizeId(Integer sizeId) { this.sizeId = sizeId; }
    public Integer getOrderId() { return orderId; }
    public void setOrderId(Integer orderId) { this.orderId = orderId; }
    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }
    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
    public BigDecimal getUnitCost() { return unitCost; }
    public void setUnitCost(BigDecimal unitCost) { this.unitCost = unitCost; }
    public BigDecimal getTotalLossCost() { return totalLossCost; }
    public void setTotalLossCost(BigDecimal totalLossCost) { this.totalLossCost = totalLossCost; }
    public LossCategory getCategory() { return category; }
    public void setCategory(LossCategory category) { this.category = category; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public Integer getReportedByUserId() { return reportedByUserId; }
    public void setReportedByUserId(Integer reportedByUserId) { this.reportedByUserId = reportedByUserId; }
    public LocalDateTime getLossDate() { return lossDate; }
    public void setLossDate(LocalDateTime lossDate) { this.lossDate = lossDate; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
