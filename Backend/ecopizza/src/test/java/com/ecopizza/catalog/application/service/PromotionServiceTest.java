package com.ecopizza.catalog.application.service;

import com.ecopizza.catalog.application.port.out.PromotionCustomerHistoryPort;
import com.ecopizza.catalog.application.usecase.promotion.PromotionCoordinator;
import com.ecopizza.catalog.application.usecase.promotion.PromotionCrudHandler;
import com.ecopizza.catalog.application.usecase.promotion.PromotionUsageHandler;
import com.ecopizza.catalog.application.usecase.promotion.PromotionValidationHandler;
import com.ecopizza.catalog.domain.model.Promotion;
import com.ecopizza.catalog.domain.port.out.PromotionRepositoryPort;
import com.ecopizza.shared.DirectTransactionPort;
import com.ecopizza.shared.NoOpCachePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@DisplayName("CU06: Gesti\u00f3n de Promociones - Pruebas TDD")
class PromotionServiceTest {

    @Mock
    private PromotionRepositoryPort promotionRepository;

    @Mock
    private PromotionCustomerHistoryPort customerHistoryPort;

    private PromotionCoordinator promotionService;

    private Promotion promotionTest;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        DirectTransactionPort txPort = new DirectTransactionPort();
        NoOpCachePort cachePort = new NoOpCachePort();
        promotionService = new PromotionCoordinator(
                new PromotionCrudHandler(promotionRepository, txPort, cachePort),
                new PromotionValidationHandler(promotionRepository, customerHistoryPort, txPort),
                new PromotionUsageHandler(promotionRepository, txPort, cachePort)
        );

        promotionTest = new Promotion();
        promotionTest.setId(1);
        promotionTest.setCode("PIZZA20");
        promotionTest.setName("20% Descuento en Pizzas");
        promotionTest.setDiscountType(Promotion.DiscountType.PERCENTAGE);
        promotionTest.setDiscountValue(new BigDecimal("20.00"));
        promotionTest.setUsageLimit(100);
        promotionTest.setUsageCount(10);
        promotionTest.setIsActive(true);
        promotionTest.setStartDate(LocalDateTime.now().minusDays(1));
        promotionTest.setEndDate(LocalDateTime.now().plusDays(30));
    }

    @Test
    @DisplayName("CU06 - Flujo Principal: Listar promociones activas [RF11]")
    void testObtenerPromocionesActivas() {
        List<Promotion> promociones = new ArrayList<>();
        promociones.add(promotionTest);
        when(promotionRepository.findByDeletedAtIsNull()).thenReturn(promociones);

        List<Promotion> promocionesEncontradas = promotionService.listarPromociones();

        assertEquals(1, promocionesEncontradas.size());
        assertTrue(promocionesEncontradas.get(0).getIsActive());
        verify(promotionRepository, times(1)).findByDeletedAtIsNull();
    }

    @Test
    @DisplayName("CU06 - Flujo Principal: Aplicar descuento v\u00e1lido a total [RF11]")
    void testAplicarDescuentoValido() {
        when(promotionRepository.findByCodeAndDeletedAtIsNull("PIZZA20")).thenReturn(Optional.of(promotionTest));

        BigDecimal montoTotal = new BigDecimal("100.00");
        Map<String, Object> resultado = promotionService.validarPromocionParaUsuario("PIZZA20", montoTotal, 1);

        assertTrue((Boolean) resultado.get("valid"), "Se esperaba true pero fue: " + resultado.get("message"));
        assertEquals(0, new BigDecimal("20.00").compareTo((BigDecimal) resultado.get("discount")));
        assertEquals(0, new BigDecimal("80.00").compareTo((BigDecimal) resultado.get("finalTotal")));
    }

    @Test
    @DisplayName("CU06 - A2: Intentar aplicar promoci\u00f3n vencida o inactiva")
    void testAplicarPromocionVencida() {
        promotionTest.setIsActive(false);
        when(promotionRepository.findByCodeAndDeletedAtIsNull("PIZZA20")).thenReturn(Optional.of(promotionTest));

        BigDecimal montoTotal = new BigDecimal("100.00");
        Map<String, Object> resultado = promotionService.validarPromocionParaUsuario("PIZZA20", montoTotal, 1);

        assertFalse((Boolean) resultado.get("valid"));
        assertEquals("Esta promoci\u00f3n no est\u00e1 disponible actualmente", resultado.get("message"));
    }

    @Test
    @DisplayName("CU06 - A3: Filtro/C\u00f3digo de promoci\u00f3n sin resultados")
    void testAplicarPromocionNoExistente() {
        when(promotionRepository.findByCodeAndDeletedAtIsNull("INVENTADO")).thenReturn(Optional.empty());

        BigDecimal montoTotal = new BigDecimal("100.00");
        Map<String, Object> resultado = promotionService.validarPromocionParaUsuario("INVENTADO", montoTotal, 1);

        assertFalse((Boolean) resultado.get("valid"));
        assertEquals("C\u00f3digo de promoci\u00f3n no v\u00e1lido", resultado.get("message"));
    }

    @Test
    @DisplayName("CU06 - Adicional: Validar l\u00edmite de usos superado")
    void testValidarLimiteUsosSuperado() {
        promotionTest.setUsageLimit(10);
        promotionTest.setUsageCount(10);
        when(promotionRepository.findByCodeAndDeletedAtIsNull("PIZZA20")).thenReturn(Optional.of(promotionTest));

        Map<String, Object> resultado = promotionService.validarPromocionParaUsuario("PIZZA20", new BigDecimal("100.00"), 1);

        assertFalse((Boolean) resultado.get("valid"));
        assertEquals("Esta promoci\u00f3n no est\u00e1 disponible actualmente", resultado.get("message"));
    }

    @Test
    @DisplayName("CU06 - Adicional: Eliminar l\u00f3gicamente y restaurar promoci\u00f3n")
    void testEliminarYRestaurarPromocion() {
        when(promotionRepository.findById(1)).thenReturn(Optional.of(promotionTest));
        when(promotionRepository.save(any(Promotion.class))).thenReturn(promotionTest);

        promotionService.eliminarPromocion(1);
        assertNotNull(promotionTest.getDeletedAt());
        verify(promotionRepository, times(1)).save(promotionTest);

        boolean restaurada = promotionService.restaurarPromocion(1);
        assertTrue(restaurada);
        assertNull(promotionTest.getDeletedAt());
        assertTrue(promotionTest.getIsActive());
        verify(promotionRepository, times(2)).save(promotionTest);
    }
}
