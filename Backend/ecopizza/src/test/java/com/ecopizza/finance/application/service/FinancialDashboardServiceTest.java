package com.ecopizza.finance.application.service;

import com.ecopizza.finance.application.dto.ProfitLossDashboardDTO;
import com.ecopizza.finance.application.port.out.FinancialMetricsReadPort;
import com.ecopizza.finance.application.usecase.dashboard.GetProfitLossDashboardHandler;
import com.ecopizza.finance.application.usecase.dashboard.ProfitLossSeriesAggregator;
import com.ecopizza.inventory.domain.model.ProductLoss;
import com.ecopizza.ordering.domain.model.Order;
import com.ecopizza.ordering.domain.model.OrderItem;
import com.ecopizza.shared.DirectTransactionPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Tests Unitarios: FinancialDashboardService")
class FinancialDashboardServiceTest {

    @Mock
    private FinancialMetricsReadPort metricsReadPort;

    private GetProfitLossDashboardHandler financialDashboardService;

    private Order order;
    private OrderItem orderItem;
    private ProductLoss productLoss;

    @BeforeEach
    void setUp() {
        financialDashboardService = new GetProfitLossDashboardHandler(
                metricsReadPort, new ProfitLossSeriesAggregator(), new DirectTransactionPort());

        order = new Order();
        order.setId(1);
        order.setStatus(Order.OrderStatus.DELIVERED);
        order.setTotal(new BigDecimal("55.00"));
        order.setSubtotal(new BigDecimal("55.00"));
        order.setDeliveryFee(BigDecimal.ZERO);
        order.setDiscount(BigDecimal.ZERO);
        order.setCreatedAt(LocalDateTime.now());

        orderItem = new OrderItem();
        orderItem.setId(1);
        orderItem.setOrderId(1);
        orderItem.setPizzaId(10);
        orderItem.setSizeId(1);
        orderItem.setQuantity(2);
        orderItem.setUnitPrice(new BigDecimal("27.50"));
        orderItem.setSizeExtra(BigDecimal.ZERO);
        orderItem.setLineTotal(new BigDecimal("55.00"));
        orderItem.setUnitCost(new BigDecimal("10.00"));
        orderItem.setLineCost(new BigDecimal("20.00"));
        orderItem.setCreatedAt(LocalDateTime.now());

        productLoss = new ProductLoss();
        productLoss.setId(1);
        productLoss.setTotalLossCost(new BigDecimal("15.00"));
        productLoss.setQuantity(new BigDecimal("3.00"));
        productLoss.setCategory(ProductLoss.LossCategory.EXPIRED);
        productLoss.setLossDate(LocalDateTime.now());
        productLoss.setCreatedAt(LocalDateTime.now());
    }

    @Test
    @DisplayName("Debe calcular correctamente m\u00e9tricas financieras de ingresos, costos directos, mermas y margen neto")
    void testGetDashboardMetrics() {
        when(metricsReadPort.findOrdersInRange(any(), any())).thenReturn(List.of(order));
        when(metricsReadPort.findOrderItemsByOrderIds(anyCollection())).thenReturn(List.of(orderItem));
        when(metricsReadPort.findProductLossesInRange(any(), any())).thenReturn(List.of(productLoss));
        when(metricsReadPort.findAllPizzas()).thenReturn(Collections.emptyList());
        when(metricsReadPort.findAllSizes()).thenReturn(Collections.emptyList());
        when(metricsReadPort.findAllExtras()).thenReturn(Collections.emptyList());

        ProfitLossDashboardDTO dashboard = financialDashboardService.getProfitLossReport(
                LocalDate.now().minusDays(7), LocalDate.now(), "DAY", false);

        assertNotNull(dashboard);
        assertEquals(new BigDecimal("55.00"), dashboard.getNetRevenue());
        assertEquals(new BigDecimal("20.00"), dashboard.getCostOfGoodsSold());
        assertEquals(new BigDecimal("35.00"), dashboard.getGrossProfit());
        assertEquals(new BigDecimal("15.00"), dashboard.getTotalProductLosses());
        assertEquals(new BigDecimal("20.00"), dashboard.getNetProfit());
    }
}
