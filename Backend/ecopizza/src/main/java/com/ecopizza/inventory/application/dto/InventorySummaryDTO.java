package com.ecopizza.inventory.application.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class InventorySummaryDTO {
    private BigDecimal totalInventoryValue;
    private BigDecimal ingredientsInventoryValue;
    private BigDecimal extrasInventoryValue;
    private int totalIngredients;
    private int totalExtras;
    private int lowStockCount;
    private int outOfStockCount;
    private List<AlertItemDTO> alerts;

    @Getter
    @Setter
    @NoArgsConstructor
    public static class AlertItemDTO {
        private String itemType; // "INGREDIENT" o "EXTRA"
        private Integer itemId;
        private String name;
        private String unit;
        private BigDecimal stockQuantity;
        private BigDecimal minStock;
        private BigDecimal unitCost;
        private String status; // "LOW_STOCK" o "OUT_OF_STOCK"
    }
}
