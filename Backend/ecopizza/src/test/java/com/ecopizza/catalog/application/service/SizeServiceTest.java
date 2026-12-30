package com.ecopizza.catalog.application.service;

import com.ecopizza.catalog.application.usecase.size.SizeManagementService;
import com.ecopizza.catalog.domain.model.Size;
import com.ecopizza.catalog.domain.port.out.SizeRepositoryPort;
import com.ecopizza.shared.DirectTransactionPort;
import com.ecopizza.shared.NoOpCachePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@DisplayName("CU15: Gestionar tama\u00f1os de pizza - Pruebas TDD")
class SizeServiceTest {

    @Mock
    private SizeRepositoryPort repository;

    private SizeManagementService service;

    private Size size;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        service = new SizeManagementService(repository, new DirectTransactionPort(), new NoOpCachePort());

        size = new Size();
        size.setId(1);
        size.setName("Familiar");
        size.setExtraCost(new BigDecimal("1.50"));
    }

    @Test
    @DisplayName("CU15 - Flujo Principal: Listar tama\u00f1os [RF27]")
    void testListar() {
        when(repository.findByDeletedAtIsNull()).thenReturn(List.of(size));

        List<Size> result = service.listarSizes();

        assertNotNull(result);
        assertEquals(1, result.size());
        verify(repository, times(1)).findByDeletedAtIsNull();
    }

    @Test
    @DisplayName("CU15 - Flujo Principal: Crear tama\u00f1o exitosamente [RF27, RF28]")
    void testCrearSize() {
        when(repository.existsByNameAndDeletedAtIsNull(anyString())).thenReturn(false);
        when(repository.findByName(anyString())).thenReturn(Optional.empty());
        when(repository.save(any(Size.class))).thenReturn(size);

        Size resultado = service.crearSize(size);

        assertNotNull(resultado);
        verify(repository, times(1)).save(size);
    }

    @Test
    @DisplayName("CU15 - Flujo Principal: Actualizar tama\u00f1o [RF27, RF28]")
    void testActualizar() {
        when(repository.findById(1)).thenReturn(Optional.of(size));
        when(repository.save(any(Size.class))).thenReturn(size);

        Size result = service.actualizarSize(1, size);

        assertNotNull(result);
        verify(repository, times(1)).findById(1);
        verify(repository, times(1)).save(size);
    }

    @Test
    @DisplayName("CU15 - Flujo Principal: Eliminar tama\u00f1o (Soft Delete) [RF27]")
    void testEliminar() {
        when(repository.findById(1)).thenReturn(Optional.of(size));
        when(repository.save(any(Size.class))).thenReturn(size);

        service.eliminarSize(1);
        verify(repository, times(1)).findById(1);
        verify(repository, times(1)).save(size);
    }

    @Test
    @DisplayName("CU15 - A1: Error al intentar crear tama\u00f1o con nombre duplicado")
    void testCrearSizeNombreDuplicado() {
        when(repository.existsByNameAndDeletedAtIsNull(anyString())).thenReturn(true);

        Exception exception = assertThrows(IllegalArgumentException.class, () -> {
            service.crearSize(size);
        });

        assertEquals("Ya existe un tama\u00f1o con ese nombre", exception.getMessage());
        verify(repository, never()).save(any(Size.class));
    }

    @Test
    @DisplayName("CU15 - A2: Error al intentar crear tama\u00f1o con multiplicador de precio negativo")
    void testCrearSizePrecioNegativo() {
        size.setExtraCost(new BigDecimal("-1.00"));
        when(repository.existsByNameAndDeletedAtIsNull(anyString())).thenReturn(false);

        Exception exception = assertThrows(IllegalArgumentException.class, () -> {
            service.crearSize(size);
        });

        assertEquals("El multiplicador de precio no puede ser negativo.", exception.getMessage());
        verify(repository, never()).save(any(Size.class));
    }

    @Test
    @DisplayName("CU15 - Flujo Alternativo: Restaurar tama\u00f1o soft-deleted [RF27]")
    void testRestaurar() {
        size.setDeletedAt(LocalDateTime.now());
        when(repository.findById(1)).thenReturn(Optional.of(size));
        when(repository.save(any(Size.class))).thenReturn(size);

        boolean result = service.restaurarSize(1);

        assertTrue(result);
        assertNull(size.getDeletedAt());
        verify(repository, times(1)).findById(1);
        verify(repository, times(1)).save(size);
    }
}
