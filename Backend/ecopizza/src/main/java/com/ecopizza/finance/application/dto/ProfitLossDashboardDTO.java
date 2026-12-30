package com.ecopizza.finance.application.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class ProfitLossDashboardDTO {
    private String startDate;
    private String endDate;
    private String groupBy;

    private int validOrdersCount;
    private int cancelledOrdersCount;
    private int lossesCount;

    private BigDecimal grossSalesSubtotal;
    private BigDecimal deliveryFeesCollected;
    private BigDecimal totalDiscounts;
    private BigDecimal netRevenue;
    private BigDecimal costOfGoodsSold;
    private BigDecimal grossProfit;
    private BigDecimal grossMarginPercent;
    private BigDecimal totalProductLosses;
    private BigDecimal netProfit;
    private BigDecimal netMarginPercent;
    private BigDecimal averageTicket;

    private List<TimelinePointDTO> timeline;
    private List<ProductProfitabilityDTO> productRanking;
    private List<LossCategoryBreakdownDTO> lossesByCategory;

    @Getter
    @Setter
    @NoArgsConstructor
    public static class TimelinePointDTO {
        private String period;
        private int ordersCount;
        private BigDecimal revenue = BigDecimal.ZERO;
        private BigDecimal cogs = BigDecimal.ZERO;
        private BigDecimal grossProfit = BigDecimal.ZERO;
        private BigDecimal losses = BigDecimal.ZERO;
        private BigDecimal netProfit = BigDecimal.ZERO;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class ProductProfitabilityDTO {
        private String itemType;
        private String itemName;
        private int unitsSold;
        private BigDecimal revenue;
        private BigDecimal cogs;
        private BigDecimal profit;
        private BigDecimal marginPercent;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class LossCategoryBreakdownDTO {
        private String category;
        private String label;
        private int count;
        private BigDecimal totalCost;
        private BigDecimal percentage;
    }
}
