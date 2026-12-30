package com.ecopizza.inventory.application.dto;

import com.ecopizza.inventory.domain.model.StockMovement;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class StockMovementDTO {
    private Integer id;
    private String itemType;
    private Integer ingredientId;
    private Integer extraId;
    private Integer sizeId;
    private String itemName;
    private String unit;
    private String movementType;
    private BigDecimal quantity;
    private BigDecimal previousStock;
    private BigDecimal newStock;
    private BigDecimal unitCost;
    private BigDecimal totalCost;
    private String referenceType;
    private Integer referenceId;
    private String reason;
    private Integer userId;
    private String userName;
    private LocalDateTime createdAt;

    public StockMovementDTO(StockMovement sm) {
        this.id = sm.getId();
        this.itemType = sm.getItemType() != null ? sm.getItemType().name() : null;
        this.ingredientId = sm.getIngredientId();
        this.extraId = sm.getExtraId();
        this.sizeId = sm.getSizeId();
        this.movementType = sm.getMovementType() != null ? sm.getMovementType().name() : null;
        this.quantity = sm.getQuantity();
        this.previousStock = sm.getPreviousStock();
        this.newStock = sm.getNewStock();
        this.unitCost = sm.getUnitCost();
        this.totalCost = sm.getTotalCost();
        this.referenceType = sm.getReferenceType();
        this.referenceId = sm.getReferenceId();
        this.reason = sm.getReason();
        this.userId = sm.getUserId();
        this.createdAt = sm.getCreatedAt();
    }
}
