package com.ecopizza.finance.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record MaterialStockAssessment(
        BigDecimal requiredQuantity,
        BigDecimal availableStock,
        BigDecimal missingQuantity,
        BigDecimal directCost,
        BigDecimal missingPurchaseCost,
        boolean sufficient
) {

    public static MaterialStockAssessment assess(BigDecimal requiredQty,
                                                   BigDecimal availableStock,
                                                   BigDecimal unitCost,
                                                   boolean itemAvailable) {
        BigDecimal req = (requiredQty != null ? requiredQty : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        BigDecimal avail = (availableStock != null ? availableStock : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        BigDecimal missing = req.compareTo(avail) > 0 ? req.subtract(avail) : BigDecimal.ZERO;
        BigDecimal uCost = unitCost != null ? unitCost : BigDecimal.ZERO;
        BigDecimal direct = req.multiply(uCost).setScale(2, RoundingMode.HALF_UP);
        BigDecimal missingCost = missing.multiply(uCost).setScale(2, RoundingMode.HALF_UP);
        boolean ok = missing.compareTo(BigDecimal.ZERO) == 0 && itemAvailable;
        return new MaterialStockAssessment(req, avail, missing, direct, missingCost, ok);
    }

    public static MaterialStockAssessment assessIntegerUnits(int requiredUnits,
                                                               int availableUnits,
                                                               BigDecimal unitCost,
                                                               boolean itemAvailable) {
        BigDecimal req = BigDecimal.valueOf(requiredUnits);
        BigDecimal avail = BigDecimal.valueOf(availableUnits);
        BigDecimal missing = req.compareTo(avail) > 0 ? req.subtract(avail) : BigDecimal.ZERO;
        BigDecimal uCost = unitCost != null ? unitCost : BigDecimal.ZERO;
        BigDecimal direct = req.multiply(uCost).setScale(2, RoundingMode.HALF_UP);
        BigDecimal missingCost = missing.multiply(uCost).setScale(2, RoundingMode.HALF_UP);
        boolean ok = missing.compareTo(BigDecimal.ZERO) == 0 && itemAvailable;
        return new MaterialStockAssessment(req, avail, missing, direct, missingCost, ok);
    }
}
