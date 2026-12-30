package com.ecopizza.finance.application.service;

import com.ecopizza.finance.application.dto.ProductionCatalogCostDTO;
import com.ecopizza.finance.application.dto.ProductionEstimateRequestDTO;
import com.ecopizza.finance.application.dto.ProductionEstimateResponseDTO;
import com.ecopizza.finance.application.port.out.ProductionCatalogReadPort;
import com.ecopizza.finance.application.port.out.ProductionCatalogReadPort.IngredientCatalogItem;
import com.ecopizza.finance.application.port.out.ProductionCatalogReadPort.PizzaCatalogItem;
import com.ecopizza.finance.application.port.out.ProductionCatalogReadPort.PizzaRecipeItemSnapshot;
import com.ecopizza.finance.application.port.out.ProductionCatalogReadPort.SizeCatalogItem;
import com.ecopizza.finance.application.usecase.costing.CalculateCatalogCostsHandler;
import com.ecopizza.finance.application.usecase.costing.EstimateProductionBatchHandler;
import com.ecopizza.finance.application.usecase.costing.ProductionCostCoordinator;
import com.ecopizza.shared.DirectTransactionPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Tests Unitarios: ProductionCostService")
class ProductionCostServiceTest {

    @Mock
    private ProductionCatalogReadPort catalogReadPort;

    private ProductionCostCoordinator productionCostService;

    private PizzaCatalogItem pizza;
    private SizeCatalogItem size;
    private IngredientCatalogItem ingredient;
    private PizzaRecipeItemSnapshot pizzaIngredient;

    @BeforeEach
    void setUp() {
        productionCostService = new ProductionCostCoordinator(
                new CalculateCatalogCostsHandler(catalogReadPort),
                new EstimateProductionBatchHandler(catalogReadPort),
                new DirectTransactionPort()
        );

        pizza = new PizzaCatalogItem(1, "Americana", "Clasicas", null, new BigDecimal("30.00"), true);
        size = new SizeCatalogItem(1, "Personal", BigDecimal.ZERO, new BigDecimal("1.00"), 50, 1);
        ingredient = new IngredientCatalogItem(
                1, "Queso", "g", new BigDecimal("1000.00"), new BigDecimal("0.05"),
                new BigDecimal("50.00"), BigDecimal.ZERO, true, false);
        pizzaIngredient = new PizzaRecipeItemSnapshot(1, 1, new BigDecimal("100.00"));
    }

    @Test
    @DisplayName("Debe listar costos de cat\u00e1logo para pizzas y extras calculando margen y costo directo")
    void testGetCatalogCosts() {
        when(catalogReadPort.findActivePizzas()).thenReturn(List.of(pizza));
        when(catalogReadPort.findActiveSizes()).thenReturn(List.of(size));
        when(catalogReadPort.findAllRecipes()).thenReturn(List.of(pizzaIngredient));
        when(catalogReadPort.findActiveIngredients()).thenReturn(List.of(ingredient));
        when(catalogReadPort.findActiveExtrasOrdered()).thenReturn(Collections.emptyList());

        ProductionCatalogCostDTO catalogCosts = productionCostService.getCatalogCosts();

        assertNotNull(catalogCosts);
        assertFalse(catalogCosts.getPizzaCosts().isEmpty());
        assertEquals(new BigDecimal("5.00"), catalogCosts.getPizzaCosts().get(0).getDirectCost());
        assertEquals(new BigDecimal("25.00"), catalogCosts.getPizzaCosts().get(0).getUnitProfit());
    }

    @Test
    @DisplayName("Debe estimar requerimientos y costos de un lote de producci\u00f3n")
    void testEstimateBatch() {
        when(catalogReadPort.findPizzaById(1)).thenReturn(Optional.of(pizza));
        when(catalogReadPort.findSizeById(1)).thenReturn(Optional.of(size));
        when(catalogReadPort.findRecipeByPizzaId(1)).thenReturn(List.of(pizzaIngredient));
        when(catalogReadPort.findAllIngredients()).thenReturn(List.of(ingredient));

        ProductionEstimateRequestDTO request = new ProductionEstimateRequestDTO();
        ProductionEstimateRequestDTO.BatchItemRequest item = new ProductionEstimateRequestDTO.BatchItemRequest();
        item.setItemType("PIZZA");
        item.setPizzaId(1);
        item.setSizeId(1);
        item.setQuantity(4);
        request.setItems(List.of(item));

        ProductionEstimateResponseDTO response = productionCostService.estimateBatch(request);

        assertNotNull(response);
        assertEquals(new BigDecimal("20.00"), response.getTotalProductionCost());
        assertEquals(2, response.getMaterials().size());
        ProductionEstimateResponseDTO.MaterialRequirementDTO ingMat = response.getMaterials().stream()
                .filter(m -> "INGREDIENT".equals(m.getItemType()))
                .findFirst().orElseThrow();
        assertEquals(new BigDecimal("400.00"), ingMat.getRequiredQuantity());
    }
}
