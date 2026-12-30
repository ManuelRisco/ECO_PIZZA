package com.ecopizza.finance.domain;

import com.ecopizza.finance.domain.model.CatalogItemEconomics;
import com.ecopizza.finance.domain.model.MaterialStockAssessment;
import com.ecopizza.finance.domain.model.ProfitLossMetrics;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Dominio DDD Puro: Finanzas y Costeo de Producci\u00f3n (Cero Spring)")
class FinanceDomainTest {

    @Test
    @DisplayName("ProfitLossMetrics calcula utilidad bruta, neta, m\u00e1rgenes y ticket promedio")
    void profitLossCalculations() {
        BigDecimal gross = ProfitLossMetrics.calculateGrossProfit(new BigDecimal("200.00"), new BigDecimal("80.00"));
        assertEquals(new BigDecimal("120.00"), gross);

        BigDecimal net = ProfitLossMetrics.calculateNetProfit(gross, new BigDecimal("20.00"));
        assertEquals(new BigDecimal("100.00"), net);

        assertEquals(new BigDecimal("60.00"),
                ProfitLossMetrics.calculateMarginPercent(gross, new BigDecimal("200.00")));
        assertEquals(new BigDecimal("50.00"),
                ProfitLossMetrics.calculateMarginPercent(net, new BigDecimal("200.00")));
        assertEquals(new BigDecimal("40.00"),
                ProfitLossMetrics.calculateAverageTicket(new BigDecimal("200.00"), 5));
        assertEquals(BigDecimal.ZERO,
                ProfitLossMetrics.calculateMarginPercent(new BigDecimal("10.00"), BigDecimal.ZERO));
    }

    @Test
    @DisplayName("CatalogItemEconomics escala recetas y calcula unidades producibles")
    void catalogEconomicsCalculations() {
        assertEquals(new BigDecimal("150.00"),
                CatalogItemEconomics.calculateScaledQuantity(new BigDecimal("100.00"), new BigDecimal("1.50")));
        assertEquals(new BigDecimal("7.50"),
                CatalogItemEconomics.calculateLineCost(new BigDecimal("150.00"), new BigDecimal("0.05")));
        assertEquals(new BigDecimal("42.00"),
                CatalogItemEconomics.calculateSalePrice(new BigDecimal("30.00"), new BigDecimal("12.00")));
        assertEquals(4,
                CatalogItemEconomics.calculateIngredientMaxUnits(true, false, new BigDecimal("450"), new BigDecimal("100")));
        assertEquals(0,
                CatalogItemEconomics.calculateIngredientMaxUnits(false, false, new BigDecimal("450"), new BigDecimal("100")));
        assertEquals(12,
                CatalogItemEconomics.calculateEffectiveProducibleUnits(true, true, 5, 12));
        assertEquals(0,
                CatalogItemEconomics.calculateEffectiveProducibleUnits(true, true, 0, 12));
    }

    @Test
    @DisplayName("MaterialStockAssessment determina faltantes y costo estimado de compra")
    void materialAssessment() {
        MaterialStockAssessment ok = MaterialStockAssessment.assess(
                new BigDecimal("200"), new BigDecimal("500"), new BigDecimal("0.05"), true);
        assertTrue(ok.sufficient());
        assertEquals(0, BigDecimal.ZERO.compareTo(ok.missingQuantity()));
        assertEquals(new BigDecimal("10.00"), ok.directCost());

        MaterialStockAssessment shortStock = MaterialStockAssessment.assess(
                new BigDecimal("400"), new BigDecimal("250"), new BigDecimal("0.10"), true);
        assertFalse(shortStock.sufficient());
        assertEquals(new BigDecimal("150.00"), shortStock.missingQuantity());
        assertEquals(new BigDecimal("15.00"), shortStock.missingPurchaseCost());
    }
}
