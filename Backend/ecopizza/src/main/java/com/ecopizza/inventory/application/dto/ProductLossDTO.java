package com.ecopizza.inventory.application.dto;

import com.ecopizza.inventory.domain.model.ProductLoss;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class ProductLossDTO {
    private Integer id;
    private String itemType;
    private Integer ingredientId;
    private Integer extraId;
    private Integer pizzaId;
    private Integer sizeId;
    private Integer orderId;
    private String itemName;
    private String unit;
    private BigDecimal quantity;
    private BigDecimal unitCost;
    private BigDecimal totalLossCost;
    private String category;
    private String reason;
    private Integer reportedByUserId;
    private String reportedByName;
    private LocalDateTime lossDate;
    private LocalDateTime createdAt;

    public ProductLossDTO(ProductLoss loss) {
        this.id = loss.getId();
        this.itemType = loss.getItemType() != null ? loss.getItemType().name() : null;
        this.ingredientId = loss.getIngredientId();
        this.extraId = loss.getExtraId();
        this.pizzaId = loss.getPizzaId();
        this.sizeId = loss.getSizeId();
        this.orderId = loss.getOrderId();
        this.itemName = loss.getItemName();
        this.unit = loss.getUnit();
        this.quantity = loss.getQuantity();
        this.unitCost = loss.getUnitCost();
        this.totalLossCost = loss.getTotalLossCost();
        this.category = loss.getCategory() != null ? loss.getCategory().name() : null;
        this.reason = loss.getReason();
        this.reportedByUserId = loss.getReportedByUserId();
        this.lossDate = loss.getLossDate();
        this.createdAt = loss.getCreatedAt();
    }
}
