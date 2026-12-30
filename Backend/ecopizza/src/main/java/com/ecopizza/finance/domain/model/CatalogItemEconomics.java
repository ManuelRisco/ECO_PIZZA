package com.ecopizza.finance.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class CatalogItemEconomics {

    public static final BigDecimal DEFAULT_RECIPE_QTY = new BigDecimal("50.00");
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private CatalogItemEconomics() {
    }

    public static BigDecimal effectiveMultiplier(BigDecimal rawMultiplier) {
        return rawMultiplier != null && rawMultiplier.compareTo(BigDecimal.ZERO) > 0
                ? rawMultiplier
                : BigDecimal.ONE;
    }

    public static BigDecimal effectiveBaseQuantity(BigDecimal rawQty) {
        return rawQty != null ? rawQty : DEFAULT_RECIPE_QTY;
    }

    public static BigDecimal calculateSalePrice(BigDecimal basePrice, BigDecimal sizeExtra) {
        BigDecimal base = basePrice != null ? basePrice : BigDecimal.ZERO;
        BigDecimal extra = sizeExtra != null ? sizeExtra : BigDecimal.ZERO;
        return base.add(extra).setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal calculateScaledQuantity(BigDecimal baseQty, BigDecimal multiplier) {
        return effectiveBaseQuantity(baseQty).multiply(effectiveMultiplier(multiplier)).setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal calculateLineCost(BigDecimal scaledQty, BigDecimal unitCost) {
        BigDecimal qty = scaledQty != null ? scaledQty : BigDecimal.ZERO;
        BigDecimal cost = unitCost != null ? unitCost : BigDecimal.ZERO;
        return qty.multiply(cost).setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal calculateUnitProfit(BigDecimal salePrice, BigDecimal directCost) {
        BigDecimal sale = salePrice != null ? salePrice : BigDecimal.ZERO;
        BigDecimal cost = directCost != null ? directCost : BigDecimal.ZERO;
        return sale.subtract(cost).setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal calculateMarginPercent(BigDecimal unitProfit, BigDecimal salePrice) {
        if (salePrice == null || salePrice.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        return (unitProfit != null ? unitProfit : BigDecimal.ZERO)
                .multiply(HUNDRED)
                .divide(salePrice, 2, RoundingMode.HALF_UP);
    }

    public static int calculateIngredientMaxUnits(boolean available, boolean deleted,
                                                  BigDecimal stockQuantity, BigDecimal baseQty) {
        BigDecimal safeBase = effectiveBaseQuantity(baseQty);
        if (!available || deleted || safeBase.compareTo(BigDecimal.ZERO) <= 0) {
            return 0;
        }
        BigDecimal stock = stockQuantity != null ? stockQuantity : BigDecimal.ZERO;
        return Math.max(0, stock.divide(safeBase, 0, RoundingMode.FLOOR).intValue());
    }

    public static int calculateEffectiveProducibleUnits(boolean pizzaAvailable,
                                                      boolean hasRecipe,
                                                      int pizzaBaseStock,
                                                      int sharedDoughStock) {
        boolean hasIngredients = !hasRecipe || pizzaBaseStock > 0;
        return (pizzaAvailable && hasIngredients) ? sharedDoughStock : 0;
    }
}
