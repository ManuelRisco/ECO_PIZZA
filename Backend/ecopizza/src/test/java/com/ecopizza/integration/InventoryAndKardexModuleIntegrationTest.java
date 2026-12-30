package com.ecopizza.integration;

import com.ecopizza.catalog.domain.model.Ingredient;
import com.ecopizza.catalog.domain.port.out.IngredientRepositoryPort;
import com.ecopizza.inventory.application.dto.ProductLossCreateDTO;
import com.ecopizza.inventory.application.dto.ProductLossDTO;
import com.ecopizza.inventory.application.dto.StockMovementDTO;
import com.ecopizza.inventory.application.dto.StockOperationRequestDTO;
import com.ecopizza.inventory.application.port.in.InventoryAdjustmentUseCase;
import com.ecopizza.inventory.application.port.in.ProductLossCommandUseCase;
import com.ecopizza.inventory.domain.model.StockMovement;
import com.ecopizza.inventory.domain.port.out.StockMovementRepositoryPort;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
@DisplayName("Test de Integraci\u00f3n del M\u00f3dulo 3: Inventario, Kardex Valorizado y Mermas")
public class InventoryAndKardexModuleIntegrationTest {

    @Autowired
    private InventoryAdjustmentUseCase inventoryAdjustmentUseCase;

    @Autowired
    private ProductLossCommandUseCase productLossCommandUseCase;

    @Autowired
    private IngredientRepositoryPort ingredientRepository;

    @Autowired
    private StockMovementRepositoryPort stockMovementRepository;

    @Test
    @DisplayName("Flujo completo: Reabastecimiento de stock, ajuste manual, registro de mermas y auditor\u00eda en Kardex")
    void testInventoryAndKardexFlow() {
        Ingredient harina = new Ingredient();
        harina.setName("Harina Especial Test " + System.currentTimeMillis());
        harina.setUnit("g");
        harina.setUnitCost(new BigDecimal("0.01"));
        harina.setStockQuantity(new BigDecimal("1000.00"));
        harina.setMinStock(new BigDecimal("500.00"));
        harina = ingredientRepository.save(harina);
        Integer ingId = harina.getId();

        StockOperationRequestDTO compraReq = new StockOperationRequestDTO();
        compraReq.setItemType("INGREDIENT");
        compraReq.setItemId(ingId);
        compraReq.setQuantity(new BigDecimal("2000.00"));
        compraReq.setReason("Compra de insumo con factura F001-123");

        StockMovementDTO movCompra = inventoryAdjustmentUseCase.restock(compraReq, 1);
        assertNotNull(movCompra.getId());
        assertEquals("PURCHASE", movCompra.getMovementType());

        Ingredient postCompra = ingredientRepository.findById(ingId).orElseThrow();
        assertEquals(new BigDecimal("3000.00"), postCompra.getStockQuantity());

        StockOperationRequestDTO ajusteReq = new StockOperationRequestDTO();
        ajusteReq.setItemType("INGREDIENT");
        ajusteReq.setItemId(ingId);
        ajusteReq.setQuantity(new BigDecimal("2800.00"));
        ajusteReq.setReason("Ajuste por conteo f\u00edsico mensual");

        StockMovementDTO movAjuste = inventoryAdjustmentUseCase.adjustStock(ajusteReq, 1);
        assertNotNull(movAjuste.getId());
        assertEquals("ADJUSTMENT", movAjuste.getMovementType());

        Ingredient postAjuste = ingredientRepository.findById(ingId).orElseThrow();
        assertEquals(new BigDecimal("2800.00"), postAjuste.getStockQuantity());

        ProductLossCreateDTO lossDTO = new ProductLossCreateDTO();
        lossDTO.setItemType("INGREDIENT");
        lossDTO.setIngredientId(ingId);
        lossDTO.setQuantity(new BigDecimal("300.00"));
        lossDTO.setCategory("EXPIRED");
        lossDTO.setReason("Humedad en almac\u00e9n");

        ProductLossDTO lossResult = productLossCommandUseCase.createLoss(lossDTO, 1);
        assertNotNull(lossResult.getId());
        assertEquals(new BigDecimal("300.00"), lossResult.getQuantity());

        Ingredient postLoss = ingredientRepository.findById(ingId).orElseThrow();
        assertEquals(new BigDecimal("2500.00"), postLoss.getStockQuantity());

        List<StockMovement> movimientos = stockMovementRepository.findByIngredientId(ingId);
        assertTrue(movimientos.size() >= 3, "El Kardex debe registrar compra, ajuste y merma");
    }
}
