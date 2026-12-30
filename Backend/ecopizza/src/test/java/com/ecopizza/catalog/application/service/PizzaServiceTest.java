package com.ecopizza.catalog.application.service;

import com.ecopizza.catalog.application.usecase.pizza.PizzaManagementService;
import com.ecopizza.catalog.domain.model.Category;
import com.ecopizza.catalog.domain.model.Pizza;
import com.ecopizza.catalog.domain.port.out.CategoryRepositoryPort;
import com.ecopizza.catalog.domain.port.out.PizzaRepositoryPort;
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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@DisplayName("CU05/CU12: Gesti\u00f3n de Pizzas y Men\u00fa - Pruebas TDD")
class PizzaServiceTest {

    @Mock
    private PizzaRepositoryPort pizzaRepository;

    @Mock
    private CategoryRepositoryPort categoryRepository;

    private PizzaManagementService pizzaService;

    private Pizza pizzaTest;
    private Category categoryTest;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        pizzaService = new PizzaManagementService(
                pizzaRepository, categoryRepository, new DirectTransactionPort(), new NoOpCachePort());

        categoryTest = new Category();
        categoryTest.setId(1);
        categoryTest.setName("Clasica");

        pizzaTest = new Pizza();
        pizzaTest.setId(1);
        pizzaTest.setName("Margherita");
        pizzaTest.setDescription("Pizza clasica");
        pizzaTest.setPrice(new BigDecimal("12.99"));
        pizzaTest.setIsAvailable(true);
        pizzaTest.setCategory(categoryTest);
    }

    @Test
    @DisplayName("CU05 - Flujo Principal: Listar todas las pizzas [RF09, RF10]")
    void testListarTodasLasPizzas() {
        List<Pizza> pizzas = new ArrayList<>();
        pizzas.add(pizzaTest);

        when(pizzaRepository.findByDeletedAtIsNull()).thenReturn(pizzas);
        List<Pizza> pizzasObtenidas = pizzaService.listarPizzas();

        assertEquals(1, pizzasObtenidas.size());
        assertEquals("Margherita", pizzasObtenidas.get(0).getName());
        verify(pizzaRepository, times(1)).findByDeletedAtIsNull();
    }

    @Test
    @DisplayName("CU05 - A2: B\u00fasqueda sin resultados (lista vac\u00eda)")
    void testBuscarPizzasSinResultados() {
        when(pizzaRepository.findByDeletedAtIsNull()).thenReturn(new ArrayList<>());
        List<Pizza> pizzasObtenidas = pizzaService.listarPizzas();

        assertTrue(pizzasObtenidas.isEmpty());
        verify(pizzaRepository, times(1)).findByDeletedAtIsNull();
    }

    @Test
    @DisplayName("CU12 - Flujo Principal: Crear una pizza exitosamente [RF23]")
    void testCrearPizzaExitosa() {
        when(categoryRepository.existsById(1)).thenReturn(true);
        when(pizzaRepository.save(pizzaTest)).thenReturn(pizzaTest);

        Pizza pizzaCreada = pizzaService.crearPizza(pizzaTest);

        assertNotNull(pizzaCreada);
        assertEquals("Margherita", pizzaCreada.getName());
        assertEquals(new BigDecimal("12.99"), pizzaCreada.getPrice());
        verify(pizzaRepository, times(1)).save(pizzaTest);
    }

    @Test
    @DisplayName("CU12 - Flujo Principal: Editar una pizza existente [RF24]")
    void testActualizarPizzaExistente() {
        when(categoryRepository.existsById(1)).thenReturn(true);
        when(pizzaRepository.findById(1)).thenReturn(Optional.of(pizzaTest));

        Pizza pizzaActualizada = new Pizza();
        pizzaActualizada.setName("Margherita Premium");
        pizzaActualizada.setPrice(new BigDecimal("15.99"));
        pizzaActualizada.setIsAvailable(true);
        pizzaActualizada.setCategory(categoryTest);

        when(pizzaRepository.save(any(Pizza.class))).thenReturn(pizzaActualizada);

        Pizza resultado = pizzaService.actualizarPizza(1, pizzaActualizada);

        assertNotNull(resultado);
        assertEquals("Margherita Premium", resultado.getName());
        verify(pizzaRepository, times(1)).findById(1);
        verify(pizzaRepository, times(1)).save(any(Pizza.class));
    }

    @Test
    @DisplayName("CU12 - Flujo Principal: Eliminar pizza (Soft Delete) [RF24]")
    void testEliminarPizzaExistente() {
        when(pizzaRepository.findById(1)).thenReturn(Optional.of(pizzaTest));
        when(pizzaRepository.save(any(Pizza.class))).thenReturn(pizzaTest);

        boolean eliminada = pizzaService.eliminarPizza(1);

        assertTrue(eliminada);
        assertNotNull(pizzaTest.getDeletedAt());
        verify(pizzaRepository, times(1)).findById(1);
        verify(pizzaRepository, times(1)).save(pizzaTest);
    }

    @Test
    @DisplayName("CU12 - A1: Error al guardar con datos incompletos")
    void testCrearPizzaDatosIncompletos() {
        Pizza emptyPizza = new Pizza();
        Exception exception = assertThrows(IllegalArgumentException.class, () -> {
            pizzaService.crearPizza(emptyPizza);
        });

        assertTrue(exception.getMessage().contains("requeridos"));
        verify(pizzaRepository, never()).save(any(Pizza.class));
    }

    @Test
    @DisplayName("CU12 - A3: Cancelar eliminaci\u00f3n / Eliminar pizza que no existe")
    void testEliminarPizzaNoExistente() {
        when(pizzaRepository.findById(999)).thenReturn(Optional.empty());

        boolean eliminada = pizzaService.eliminarPizza(999);

        assertFalse(eliminada);
        verify(pizzaRepository, times(1)).findById(999);
        verify(pizzaRepository, never()).save(any());
    }

    @Test
    @DisplayName("CU12 - Flujo Alternativo: Restaurar pizza soft-deleted [RF24]")
    void testRestaurarPizza() {
        pizzaTest.setDeletedAt(LocalDateTime.now());
        when(pizzaRepository.findById(1)).thenReturn(Optional.of(pizzaTest));
        when(pizzaRepository.save(any(Pizza.class))).thenReturn(pizzaTest);

        boolean restaurada = pizzaService.restaurarPizza(1);

        assertTrue(restaurada);
        assertNull(pizzaTest.getDeletedAt());
        verify(pizzaRepository, times(1)).findById(1);
        verify(pizzaRepository, times(1)).save(pizzaTest);
    }
}
