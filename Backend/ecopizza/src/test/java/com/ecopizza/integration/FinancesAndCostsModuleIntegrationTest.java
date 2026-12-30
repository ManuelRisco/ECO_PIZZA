package com.ecopizza.integration;

import com.ecopizza.finance.application.dto.ProfitLossDashboardDTO;
import com.ecopizza.finance.application.port.in.FinancialDashboardUseCase;
import com.ecopizza.identity.domain.model.Usuario;
import com.ecopizza.identity.domain.port.out.UsuarioRepositoryPort;
import com.ecopizza.inventory.domain.model.ProductLoss;
import com.ecopizza.inventory.domain.port.out.ProductLossRepositoryPort;
import com.ecopizza.ordering.domain.model.Order;
import com.ecopizza.ordering.domain.model.OrderItem;
import com.ecopizza.ordering.domain.port.out.OrderItemRepositoryPort;
import com.ecopizza.ordering.domain.port.out.OrderRepositoryPort;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
@DisplayName("Test de Integraci\u00f3n del M\u00f3dulo 5: Finanzas, Costos Directos y Rentabilidad Neta")
public class FinancesAndCostsModuleIntegrationTest {

    @Autowired
    private FinancialDashboardUseCase financialDashboardService;

    @Autowired
    private OrderRepositoryPort orderRepository;

    @Autowired
    private OrderItemRepositoryPort orderItemRepository;

    @Autowired
    private ProductLossRepositoryPort productLossRepository;

    @Autowired
    private UsuarioRepositoryPort usuarioRepository;

    @Test
    @DisplayName("C\u00e1lculo \u00edntegro de rentabilidad: Ingresos brutos - Costo de insumos vendidos - Mermas = Ganancia Neta")
    void testFinancialProfitLossCalculation() {
        Usuario usuario = usuarioRepository.findByEmail("finanzas_test@pizzahut.com")
                .orElseGet(() -> {
                    Usuario u = new Usuario();
                    u.setName("Cliente Finanzas");
                    u.setEmail("finanzas_test_" + System.currentTimeMillis() + "@pizzahut.com");
                    u.setPasswordHash("$2a$10$N.ZOmG4byf24u5U5u5u5u.abcdefghijklmnopqrstuvw");
                    u.setRole(Usuario.Role.CUSTOMER);
                    return usuarioRepository.save(u);
                });

        Order order = new Order();
        order.setUserId(usuario.getId().intValue());
        order.setStatus(Order.OrderStatus.DELIVERED);
        order.setDeliveryType(Order.DeliveryType.PICKUP);
        order.setPaymentMethodId(1);
        order.setSubtotal(new BigDecimal("100.00"));
        order.setDeliveryFee(BigDecimal.ZERO);
        order.setDiscount(BigDecimal.ZERO);
        order.setTotal(new BigDecimal("100.00"));
        order.setStockSettled("DEDUCTED");
        order.setCreatedAt(LocalDateTime.now());
        order = orderRepository.save(order);

        OrderItem item = new OrderItem();
        item.setOrderId(order.getId());
        item.setItemType("PIZZA");
        item.setPizzaId(1);
        item.setSizeId(1);
        item.setQuantity(2);
        item.setUnitPrice(new BigDecimal("50.00"));
        item.setSizeExtra(BigDecimal.ZERO);
        item.setLineTotal(new BigDecimal("100.00"));
        item.setUnitCost(new BigDecimal("18.00"));
        item.setLineCost(new BigDecimal("36.00"));
        item.setCreatedAt(LocalDateTime.now());
        orderItemRepository.save(item);

        ProductLoss loss = new ProductLoss();
        loss.setItemType(ProductLoss.ItemType.INGREDIENT);
        loss.setIngredientId(1);
        loss.setItemName("Insumo Test Merma");
        loss.setCategory(ProductLoss.LossCategory.DAMAGED);
        loss.setQuantity(new BigDecimal("2.00"));
        loss.setUnitCost(new BigDecimal("7.00"));
        loss.setTotalLossCost(new BigDecimal("14.00"));
        loss.setReason("Insumo derramado en mesada");
        loss.setLossDate(LocalDateTime.now());
        loss.setCreatedAt(LocalDateTime.now());
        productLossRepository.save(loss);

        ProfitLossDashboardDTO dashboard = financialDashboardService.getProfitLossReport(
                LocalDate.now(), LocalDate.now(), "DAY", false);

        assertNotNull(dashboard);
        assertTrue(dashboard.getNetRevenue().compareTo(BigDecimal.ZERO) > 0);
        assertTrue(dashboard.getCostOfGoodsSold().compareTo(BigDecimal.ZERO) > 0);
        assertTrue(dashboard.getTotalProductLosses().compareTo(BigDecimal.ZERO) > 0);

        BigDecimal grossRevenue = dashboard.getNetRevenue();
        BigDecimal productionCosts = dashboard.getCostOfGoodsSold();
        BigDecimal grossProfit = dashboard.getGrossProfit();
        assertEquals(grossRevenue.subtract(productionCosts), grossProfit);

        BigDecimal lossCosts = dashboard.getTotalProductLosses();
        BigDecimal netProfit = dashboard.getNetProfit();
        assertEquals(grossProfit.subtract(lossCosts), netProfit);
    }
}
