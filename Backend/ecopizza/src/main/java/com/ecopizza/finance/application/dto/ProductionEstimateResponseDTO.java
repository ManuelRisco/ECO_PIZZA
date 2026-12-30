package com.ecopizza.finance.application.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class ProductionEstimateResponseDTO {
    private int totalUnits;
    private BigDecimal totalProductionCost;
    private BigDecimal projectedRevenue;
    private BigDecimal projectedGrossProfit;
    private BigDecimal projectedMarginPercent;
    private BigDecimal totalMissingPurchaseCost;
    private boolean canProduceWithCurrentStock;
    private List<BatchLineEstimateDTO> lines;
    private List<MaterialRequirementDTO> materials;

    @Getter
    @Setter
    @NoArgsConstructor
    public static class BatchLineEstimateDTO {
        private String itemType;
        private String itemName;
        private int quantity;
        private BigDecimal unitDirectCost;
        private BigDecimal totalDirectCost;
        private BigDecimal unitSalePrice;
        private BigDecimal projectedRevenue;
        private BigDecimal projectedGrossProfit;
        private BigDecimal profitMargin;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class MaterialRequirementDTO {
        private String itemType; // "INGREDIENT" o "EXTRA"
        private Integer itemId;
        private String name;
        private String unit;
        private BigDecimal unitCost;
        private BigDecimal requiredQuantity;
        private BigDecimal availableStock;
        private BigDecimal missingQuantity;
        private BigDecimal totalDirectCost;
        private BigDecimal missingPurchaseCost;
        private boolean sufficient;
    }
}
