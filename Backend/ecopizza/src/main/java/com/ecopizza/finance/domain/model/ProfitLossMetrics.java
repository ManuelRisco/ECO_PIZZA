package com.ecopizza.finance.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class ProfitLossMetrics {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private ProfitLossMetrics() {
    }

    public static BigDecimal round(BigDecimal amount) {
        return amount != null ? amount.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal calculateGrossProfit(BigDecimal revenue, BigDecimal cogs) {
        return round(revenue).subtract(round(cogs)).setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal calculateNetProfit(BigDecimal grossProfit, BigDecimal losses) {
        return round(grossProfit).subtract(round(losses)).setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal calculateMarginPercent(BigDecimal profit, BigDecimal revenue) {
        BigDecimal roundedRevenue = round(revenue);
        if (roundedRevenue.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        return round(profit).multiply(HUNDRED).divide(roundedRevenue, 2, RoundingMode.HALF_UP);
    }

    public static BigDecimal calculateAverageTicket(BigDecimal netRevenue, int validOrdersCount) {
        if (validOrdersCount <= 0) {
            return BigDecimal.ZERO;
        }
        return round(netRevenue).divide(BigDecimal.valueOf(validOrdersCount), 2, RoundingMode.HALF_UP);
    }

    public static BigDecimal calculateSharePercent(BigDecimal part, BigDecimal total) {
        BigDecimal safeTotal = total != null ? total : BigDecimal.ZERO;
        if (safeTotal.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        return round(part).multiply(HUNDRED).divide(safeTotal, 2, RoundingMode.HALF_UP);
    }

    public static String lossCategoryLabel(String categoryName) {
        if (categoryName == null) {
            return "Otras Mermas";
        }
        return switch (categoryName) {
            case "EXPIRED" -> "Vencimiento / Caducidad";
            case "DAMAGED" -> "Da\u00f1ado / Deteriorado";
            case "KITCHEN_ERROR" -> "Error en Cocina / Horno";
            case "CANCELLED_ORDER" -> "Pedido Cancelado en Preparaci\u00f3n";
            default -> "Otras Mermas";
        };
    }
}
