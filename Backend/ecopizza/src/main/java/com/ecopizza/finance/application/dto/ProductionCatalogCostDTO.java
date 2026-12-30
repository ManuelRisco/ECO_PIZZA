package com.ecopizza.finance.application.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class ProductionCatalogCostDTO {
    private List<PizzaSizeCostDTO> pizzaCosts;
    private List<ExtraCostDTO> extraCosts;

    @Getter
    @Setter
    @NoArgsConstructor
    public static class PizzaSizeCostDTO {
        private Integer pizzaId;
        private String pizzaName;
        private String categoryName;
        private String imageUrl;
        private boolean isAvailable;
        private Integer sizeId;
        private String sizeName;
        private BigDecimal recipeMultiplier;
        private BigDecimal salePrice;
        private BigDecimal directCost;
        private BigDecimal unitProfit;
        private BigDecimal profitMargin;
        private int maxProducibleUnits;
        private List<RecipeLineCostDTO> ingredients;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class RecipeLineCostDTO {
        private Integer ingredientId;
        private String ingredientName;
        private String unit;
        private BigDecimal quantityPerUnit;
        private BigDecimal unitCost;
        private BigDecimal lineCost;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class ExtraCostDTO {
        private Integer extraId;
        private String name;
        private String category;
        private String imageUrl;
        private boolean isAvailable;
        private BigDecimal salePrice;
        private BigDecimal directCost;
        private BigDecimal unitProfit;
        private BigDecimal profitMargin;
        private int availableStock;
    }
}
