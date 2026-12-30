package com.ecopizza.finance.application.usecase.dashboard;

import com.ecopizza.catalog.domain.model.Extra;
import com.ecopizza.catalog.domain.model.Pizza;
import com.ecopizza.catalog.domain.model.Size;
import com.ecopizza.finance.application.dto.ProfitLossDashboardDTO;
import com.ecopizza.finance.domain.model.ProfitLossMetrics;
import com.ecopizza.inventory.domain.model.ProductLoss;
import com.ecopizza.ordering.domain.model.Order;
import com.ecopizza.ordering.domain.model.OrderItem;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ProfitLossSeriesAggregator {

    public BigDecimal aggregateOrderItemsAndRanking(List<OrderItem> orderItems,
                                                      Map<Integer, Order> validOrderMap,
                                                      Map<Integer, Pizza> pizzaMap,
                                                      Map<Integer, Extra> extraMap,
                                                      Map<Integer, Size> sizeMap,
                                                      Map<String, ProfitLossDashboardDTO.TimelinePointDTO> timelineMap,
                                                      Map<String, ProfitLossDashboardDTO.ProductProfitabilityDTO> productRankingMap,
                                                      DateTimeFormatter periodFormatter) {
        BigDecimal totalCogs = BigDecimal.ZERO;
        Set<Integer> validOrderIds = validOrderMap.keySet();

        for (OrderItem item : orderItems) {
            if (item.getOrderId() == null || !validOrderIds.contains(item.getOrderId())) {
                continue;
            }
            Order parentOrder = validOrderMap.get(item.getOrderId());
            int qty = item.getQuantity() != null ? item.getQuantity() : 1;
            BigDecimal lineRevenue = item.getLineTotal() != null ? item.getLineTotal() : BigDecimal.ZERO;
            BigDecimal lineCost = item.getLineCost() != null ? item.getLineCost() : BigDecimal.ZERO;

            totalCogs = totalCogs.add(lineCost);

            String periodKey = formatPeriod(parentOrder.getCreatedAt(), periodFormatter);
            ProfitLossDashboardDTO.TimelinePointDTO tp = timelineMap.get(periodKey);
            if (tp != null) {
                tp.setCogs(tp.getCogs().add(lineCost));
            }

            String itemType = "EXTRA".equalsIgnoreCase(item.getItemType()) ? "EXTRA" : "PIZZA";
            String prodKey;
            String prodName;
            if ("EXTRA".equals(itemType)) {
                prodKey = "EXTRA_" + item.getExtraId();
                Extra ext = item.getExtraId() != null ? extraMap.get(item.getExtraId()) : null;
                prodName = ext != null ? ext.getName() : "Extra #" + item.getExtraId();
            } else {
                prodKey = "PIZZA_" + item.getPizzaId() + "_" + item.getSizeId();
                Pizza piz = item.getPizzaId() != null ? pizzaMap.get(item.getPizzaId()) : null;
                Size sz = item.getSizeId() != null ? sizeMap.get(item.getSizeId()) : null;
                String pName = piz != null ? piz.getName() : "Pizza #" + item.getPizzaId();
                prodName = sz != null ? pName + " (" + sz.getName() + ")" : pName;
            }

            ProfitLossDashboardDTO.ProductProfitabilityDTO rank = productRankingMap.computeIfAbsent(prodKey, k -> {
                ProfitLossDashboardDTO.ProductProfitabilityDTO r = new ProfitLossDashboardDTO.ProductProfitabilityDTO();
                r.setItemType(itemType);
                r.setItemName(prodName);
                r.setUnitsSold(0);
                r.setRevenue(BigDecimal.ZERO);
                r.setCogs(BigDecimal.ZERO);
                r.setProfit(BigDecimal.ZERO);
                r.setMarginPercent(BigDecimal.ZERO);
                return r;
            });
            rank.setUnitsSold(rank.getUnitsSold() + qty);
            rank.setRevenue(rank.getRevenue().add(lineRevenue));
            rank.setCogs(rank.getCogs().add(lineCost));
        }

        return totalCogs;
    }

    public LossAggregationResult aggregateLosses(List<ProductLoss> losses,
                                                 Map<String, ProfitLossDashboardDTO.TimelinePointDTO> timelineMap,
                                                 DateTimeFormatter periodFormatter) {
        BigDecimal totalLosses = BigDecimal.ZERO;
        Map<ProductLoss.LossCategory, Integer> lossCountByCat = new LinkedHashMap<>();
        Map<ProductLoss.LossCategory, BigDecimal> lossCostByCat = new LinkedHashMap<>();
        for (ProductLoss.LossCategory cat : ProductLoss.LossCategory.values()) {
            lossCountByCat.put(cat, 0);
            lossCostByCat.put(cat, BigDecimal.ZERO);
        }

        for (ProductLoss loss : losses) {
            BigDecimal cost = loss.getTotalLossCost() != null ? loss.getTotalLossCost() : BigDecimal.ZERO;
            totalLosses = totalLosses.add(cost);
            if (loss.getCategory() != null) {
                lossCountByCat.merge(loss.getCategory(), 1, Integer::sum);
                lossCostByCat.merge(loss.getCategory(), cost, BigDecimal::add);
            }

            String periodKey = formatPeriod(loss.getLossDate(), periodFormatter);
            ProfitLossDashboardDTO.TimelinePointDTO tp = timelineMap.computeIfAbsent(periodKey, k -> {
                ProfitLossDashboardDTO.TimelinePointDTO p = new ProfitLossDashboardDTO.TimelinePointDTO();
                p.setPeriod(k);
                return p;
            });
            tp.setLosses(tp.getLosses().add(cost));
        }

        List<ProfitLossDashboardDTO.LossCategoryBreakdownDTO> lossesByCategory = new ArrayList<>();
        for (ProductLoss.LossCategory cat : ProductLoss.LossCategory.values()) {
            BigDecimal catCost = ProfitLossMetrics.round(lossCostByCat.get(cat));
            BigDecimal pct = ProfitLossMetrics.calculateSharePercent(catCost, totalLosses);
            ProfitLossDashboardDTO.LossCategoryBreakdownDTO b = new ProfitLossDashboardDTO.LossCategoryBreakdownDTO();
            b.setCategory(cat.name());
            b.setLabel(ProfitLossMetrics.lossCategoryLabel(cat.name()));
            b.setCount(lossCountByCat.get(cat));
            b.setTotalCost(catCost);
            b.setPercentage(pct);
            lossesByCategory.add(b);
        }

        return new LossAggregationResult(totalLosses, lossesByCategory);
    }

    public List<ProfitLossDashboardDTO.TimelinePointDTO> finalizeTimeline(
            Map<String, ProfitLossDashboardDTO.TimelinePointDTO> timelineMap) {
        List<ProfitLossDashboardDTO.TimelinePointDTO> timeline = new ArrayList<>();
        for (ProfitLossDashboardDTO.TimelinePointDTO tp : timelineMap.values()) {
            BigDecimal rev = ProfitLossMetrics.round(tp.getRevenue());
            BigDecimal cg = ProfitLossMetrics.round(tp.getCogs());
            BigDecimal ls = ProfitLossMetrics.round(tp.getLosses());
            BigDecimal gp = ProfitLossMetrics.calculateGrossProfit(rev, cg);
            BigDecimal np = ProfitLossMetrics.calculateNetProfit(gp, ls);
            tp.setRevenue(rev);
            tp.setCogs(cg);
            tp.setLosses(ls);
            tp.setGrossProfit(gp);
            tp.setNetProfit(np);
            timeline.add(tp);
        }
        return timeline;
    }

    public List<ProfitLossDashboardDTO.ProductProfitabilityDTO> finalizeProductRanking(
            Map<String, ProfitLossDashboardDTO.ProductProfitabilityDTO> productRankingMap) {
        List<ProfitLossDashboardDTO.ProductProfitabilityDTO> productRanking = new ArrayList<>(productRankingMap.values());
        for (ProfitLossDashboardDTO.ProductProfitabilityDTO r : productRanking) {
            BigDecimal rev = ProfitLossMetrics.round(r.getRevenue());
            BigDecimal cg = ProfitLossMetrics.round(r.getCogs());
            BigDecimal pf = ProfitLossMetrics.calculateGrossProfit(rev, cg);
            BigDecimal mg = ProfitLossMetrics.calculateMarginPercent(pf, rev);
            r.setRevenue(rev);
            r.setCogs(cg);
            r.setProfit(pf);
            r.setMarginPercent(mg);
        }
        productRanking.sort(Comparator.comparing(ProfitLossDashboardDTO.ProductProfitabilityDTO::getProfit).reversed());
        return productRanking;
    }

    public String formatPeriod(LocalDateTime dt, DateTimeFormatter formatter) {
        if (dt == null) {
            return LocalDate.now().format(formatter);
        }
        return dt.format(formatter);
    }

    public record LossAggregationResult(
            BigDecimal totalLosses,
            List<ProfitLossDashboardDTO.LossCategoryBreakdownDTO> lossesByCategory
    ) {}
}
