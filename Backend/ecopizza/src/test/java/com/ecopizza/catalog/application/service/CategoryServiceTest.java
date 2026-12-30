package com.ecopizza.catalog.application.service;

import com.ecopizza.catalog.application.usecase.category.CategoryManagementService;
import com.ecopizza.catalog.domain.model.Category;
import com.ecopizza.catalog.domain.port.out.CategoryRepositoryPort;
import com.ecopizza.catalog.domain.port.out.PizzaRepositoryPort;
import com.ecopizza.shared.DirectTransactionPort;
import com.ecopizza.shared.NoOpCachePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Test de Servicios: CategoryService")
public class CategoryServiceTest {

    @Mock
    private CategoryRepositoryPort categoryRepository;

    @Mock
    private PizzaRepositoryPort pizzaRepository;

    private CategoryManagementService categoryService;

    private Category categoryTest;

    @BeforeEach
    void setUp() {
        categoryService = new CategoryManagementService(
                categoryRepository, pizzaRepository, new DirectTransactionPort(), new NoOpCachePort());

        categoryTest = new Category();
        categoryTest.setId(1);
        categoryTest.setName("Pizzas Cl\u00e1sicas");
        categoryTest.setDescription("Las de toda la vida");
        categoryTest.setDisplayOrder(1);
    }

    @Test
    @DisplayName("CU13 - Flujo Principal: Listar categor\u00edas [RF25]")
    void testListarCategorias() {
        List<Category> categorias = new ArrayList<>();
        categorias.add(categoryTest);
        when(categoryRepository.findByDeletedAtIsNull()).thenReturn(categorias);

        List<Category> resultado = categoryService.listarCategorias();

        assertEquals(1, resultado.size());
        assertEquals("Pizzas Cl\u00e1sicas", resultado.get(0).getName());
        verify(categoryRepository, times(1)).findByDeletedAtIsNull();
    }

    @Test
    @DisplayName("CU13 - Flujo Principal: Crear categor\u00eda exitosamente [RF25, RF26]")
    void testCrearCategoria() {
        when(categoryRepository.findByName(any())).thenReturn(Optional.empty());
        when(categoryRepository.save(any(Category.class))).thenReturn(categoryTest);

        Category resultado = categoryService.crearCategoria(categoryTest);

        assertNotNull(resultado);
        assertEquals("Pizzas Cl\u00e1sicas", resultado.getName());
        verify(categoryRepository, times(1)).save(categoryTest);
    }

    @Test
    @DisplayName("CU13 - Flujo Principal: Actualizar categor\u00eda existente [RF25, RF26]")
    void testActualizarCategoria() {
        when(categoryRepository.findById(1)).thenReturn(Optional.of(categoryTest));
        when(categoryRepository.save(any(Category.class))).thenReturn(categoryTest);

        Category actualizada = new Category();
        actualizada.setName("Pizzas Premium");

        Category resultado = categoryService.actualizarCategoria(1, actualizada);

        assertNotNull(resultado);
        verify(categoryRepository, times(1)).findById(1);
        verify(categoryRepository, times(1)).save(any(Category.class));
    }

    @Test
    @DisplayName("CU13 - Flujo Principal: Eliminar categor\u00eda (Soft delete) [RF25]")
    void testEliminarCategoria() {
        when(categoryRepository.findById(1)).thenReturn(Optional.of(categoryTest));
        when(pizzaRepository.existsByCategoryIdAndDeletedAtIsNull(1)).thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenReturn(categoryTest);

        boolean resultado = categoryService.eliminarCategoria(1);

        assertTrue(resultado);
        assertNotNull(categoryTest.getDeletedAt());
        verify(categoryRepository, times(1)).findById(1);
        verify(categoryRepository, times(1)).save(categoryTest);
        verifyNoMoreInteractions(categoryRepository);
    }

    @Test
    @DisplayName("CU13 - Flujo Alternativo: Restaurar categor\u00eda soft-deleted [RF25]")
    void testRestaurarCategoria() {
        categoryTest.setDeletedAt(LocalDateTime.now());
        when(categoryRepository.findById(1)).thenReturn(Optional.of(categoryTest));
        when(categoryRepository.save(any(Category.class))).thenReturn(categoryTest);

        boolean resultado = categoryService.restaurarCategoria(1);

        assertTrue(resultado);
        assertNull(categoryTest.getDeletedAt());
        verify(categoryRepository, times(1)).findById(1);
        verify(categoryRepository, times(1)).save(categoryTest);
    }

    @Test
    @DisplayName("CU13 - A1: Error al intentar crear categor\u00eda con nombre duplicado")
    void testCrearCategoriaNombreDuplicado() {
        when(categoryRepository.findByName("Pizzas Cl\u00e1sicas")).thenReturn(Optional.of(categoryTest));

        Exception exception = assertThrows(IllegalArgumentException.class, () -> {
            categoryService.crearCategoria(categoryTest);
        });

        assertEquals("El nombre de la categor\u00eda ya est\u00e1 registrado.", exception.getMessage());
    }

    @Test
    @DisplayName("CU13 - A2: Error al intentar eliminar categor\u00eda con dependencias (en uso)")
    void testEliminarCategoriaConDependencias() {
        when(categoryRepository.findById(1)).thenReturn(Optional.of(categoryTest));
        when(pizzaRepository.existsByCategoryIdAndDeletedAtIsNull(1)).thenReturn(true);

        Exception exception = assertThrows(IllegalStateException.class, () -> {
            categoryService.eliminarCategoria(1);
        });

        assertTrue(exception.getMessage().contains("est\u00e1 en uso por una pizza activa"));
    }

    @Test
    @DisplayName("CU13 - A3: Error al guardar con datos incompletos (sin nombre)")
    void testGuardarCategoriaSinNombre() {
        Category catInvalida = new Category();

        Exception exception = assertThrows(IllegalArgumentException.class, () -> {
            categoryService.crearCategoria(catInvalida);
        });

        assertEquals("Debe ingresar un nombre v\u00e1lido para la categor\u00eda.", exception.getMessage());
    }
}
