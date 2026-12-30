package com.ecopizza.finance.application.usecase.dashboard;

import com.ecopizza.catalog.domain.model.Extra;
import com.ecopizza.catalog.domain.model.Pizza;
import com.ecopizza.catalog.domain.model.Size;
import com.ecopizza.finance.application.dto.ProfitLossDashboardDTO;
import com.ecopizza.finance.application.port.in.FinancialDashboardUseCase;
import com.ecopizza.finance.application.port.out.FinancialMetricsReadPort;
import com.ecopizza.finance.domain.model.ProfitLossMetrics;
import com.ecopizza.inventory.domain.model.ProductLoss;
import com.ecopizza.ordering.domain.model.Order;
import com.ecopizza.ordering.domain.model.OrderItem;
import com.ecopizza.shared.domain.port.out.TransactionPort;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

public class GetProfitLossDashboardHandler implements FinancialDashboardUseCase {

    private static final DateTimeFormatter DAY_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("yyyy-MM");

    private final FinancialMetricsReadPort metricsReadPort;
    private final ProfitLossSeriesAggregator aggregator;
    private final TransactionPort transactionPort;

    public GetProfitLossDashboardHandler(FinancialMetricsReadPort metricsReadPort,
                                         ProfitLossSeriesAggregator aggregator,
                                         TransactionPort transactionPort) {
        this.metricsReadPort = metricsReadPort;
        this.aggregator = aggregator;
        this.transactionPort = transactionPort;
    }

    @Override
    public ProfitLossDashboardDTO getProfitLossReport(LocalDate startDate,
                                                      LocalDate endDate,
                                                      String groupBy,
                                                      boolean onlyDelivered) {
        return transactionPort.executeReadOnly(() -> computeReport(startDate, endDate, groupBy, onlyDelivered));
    }

    private ProfitLossDashboardDTO computeReport(LocalDate startDate,
                                                 LocalDate endDate,
                                                 String groupBy,
                                                 boolean onlyDelivered) {
        LocalDateTime startDt = startDate != null ? startDate.atStartOfDay() : null;
        LocalDateTime endDt = endDate != null ? endDate.atTime(LocalTime.MAX) : null;
        boolean byMonth = "MONTH".equalsIgnoreCase(groupBy);
        DateTimeFormatter periodFormatter = byMonth ? MONTH_FMT : DAY_FMT;

        List<Order> allOrders = metricsReadPort.findOrdersInRange(startDt, endDt).stream()
                .filter(o -> isWithinRange(o.getCreatedAt(), startDt, endDt))
                .toList();

        List<ProductLoss> allLosses = metricsReadPort.findProductLossesInRange(startDt, endDt).stream()
                .filter(l -> isWithinRange(l.getLossDate(), startDt, endDt))
                .toList();

        int validOrdersCount = 0;
        int cancelledOrdersCount = 0;
        BigDecimal grossSalesSubtotal = BigDecimal.ZERO;
        BigDecimal deliveryFeesCollected = BigDecimal.ZERO;
        BigDecimal totalDiscounts = BigDecimal.ZERO;
        BigDecimal netRevenue = BigDecimal.ZERO;

        Map<Integer, Order> validOrderMap = new HashMap<>();
        Map<String, ProfitLossDashboardDTO.TimelinePointDTO> timelineMap = new TreeMap<>();

        for (Order o : allOrders) {
            if (o.getStatus() == Order.OrderStatus.CANCELLED) {
                cancelledOrdersCount++;
                continue;
            }
            if (onlyDelivered && o.getStatus() != Order.OrderStatus.DELIVERED) {
                continue;
            }
            validOrdersCount++;
            validOrderMap.put(o.getId(), o);

            BigDecimal sub = o.getSubtotal() != null ? o.getSubtotal() : BigDecimal.ZERO;
            BigDecimal fee = o.getDeliveryFee() != null ? o.getDeliveryFee() : BigDecimal.ZERO;
            BigDecimal disc = o.getDiscount() != null ? o.getDiscount() : BigDecimal.ZERO;
            BigDecimal tot = o.getTotal() != null ? o.getTotal() : sub.add(fee).subtract(disc);

            grossSalesSubtotal = grossSalesSubtotal.add(sub);
            deliveryFeesCollected = deliveryFeesCollected.add(fee);
            totalDiscounts = totalDiscounts.add(disc);
            netRevenue = netRevenue.add(tot);

            String periodKey = aggregator.formatPeriod(o.getCreatedAt(), periodFormatter);
            ProfitLossDashboardDTO.TimelinePointDTO tp = timelineMap.computeIfAbsent(periodKey, k -> {
                ProfitLossDashboardDTO.TimelinePointDTO p = new ProfitLossDashboardDTO.TimelinePointDTO();
                p.setPeriod(k);
                return p;
            });
            tp.setOrdersCount(tp.getOrdersCount() + 1);
            tp.setRevenue(tp.getRevenue().add(tot));
        }

        Map<Integer, Pizza> pizzaMap = metricsReadPort.findAllPizzas().stream()
                .collect(Collectors.toMap(Pizza::getId, Function.identity(), (a, b) -> a));
        Map<Integer, Extra> extraMap = metricsReadPort.findAllExtras().stream()
                .collect(Collectors.toMap(Extra::getId, Function.identity(), (a, b) -> a));
        Map<Integer, Size> sizeMap = metricsReadPort.findAllSizes().stream()
                .collect(Collectors.toMap(Size::getId, Function.identity(), (a, b) -> a));

        Map<String, ProfitLossDashboardDTO.ProductProfitabilityDTO> productRankingMap = new HashMap<>();
        BigDecimal totalCogs = BigDecimal.ZERO;
        if (!validOrderMap.isEmpty()) {
            List<OrderItem> orderItems = metricsReadPort.findOrderItemsByOrderIds(validOrderMap.keySet());
            totalCogs = aggregator.aggregateOrderItemsAndRanking(
                    orderItems, validOrderMap, pizzaMap, extraMap, sizeMap,
                    timelineMap, productRankingMap, periodFormatter);
        }

        ProfitLossSeriesAggregator.LossAggregationResult lossResult =
                aggregator.aggregateLosses(allLosses, timelineMap, periodFormatter);

        BigDecimal roundedNetRevenue = ProfitLossMetrics.round(netRevenue);
        BigDecimal roundedCogs = ProfitLossMetrics.round(totalCogs);
        BigDecimal grossProfit = ProfitLossMetrics.calculateGrossProfit(roundedNetRevenue, roundedCogs);
        BigDecimal roundedLosses = ProfitLossMetrics.round(lossResult.totalLosses());
        BigDecimal netProfit = ProfitLossMetrics.calculateNetProfit(grossProfit, roundedLosses);

        ProfitLossDashboardDTO dto = new ProfitLossDashboardDTO();
        dto.setStartDate(startDate != null ? startDate.toString() : null);
        dto.setEndDate(endDate != null ? endDate.toString() : null);
        dto.setGroupBy(byMonth ? "MONTH" : "DAY");
        dto.setValidOrdersCount(validOrdersCount);
        dto.setCancelledOrdersCount(cancelledOrdersCount);
        dto.setLossesCount(allLosses.size());
        dto.setGrossSalesSubtotal(ProfitLossMetrics.round(grossSalesSubtotal));
        dto.setDeliveryFeesCollected(ProfitLossMetrics.round(deliveryFeesCollected));
        dto.setTotalDiscounts(ProfitLossMetrics.round(totalDiscounts));
        dto.setNetRevenue(roundedNetRevenue);
        dto.setCostOfGoodsSold(roundedCogs);
        dto.setGrossProfit(grossProfit);
        dto.setGrossMarginPercent(ProfitLossMetrics.calculateMarginPercent(grossProfit, roundedNetRevenue));
        dto.setTotalProductLosses(roundedLosses);
        dto.setNetProfit(netProfit);
        dto.setNetMarginPercent(ProfitLossMetrics.calculateMarginPercent(netProfit, roundedNetRevenue));
        dto.setAverageTicket(ProfitLossMetrics.calculateAverageTicket(roundedNetRevenue, validOrdersCount));
        dto.setTimeline(aggregator.finalizeTimeline(timelineMap));
        dto.setProductRanking(aggregator.finalizeProductRanking(productRankingMap));
        dto.setLossesByCategory(lossResult.lossesByCategory());
        return dto;
    }

    private boolean isWithinRange(LocalDateTime dt, LocalDateTime start, LocalDateTime end) {
        if (dt == null) return false;
        if (start != null && dt.isBefore(start)) return false;
        if (end != null && dt.isAfter(end)) return false;
        return true;
    }
}
