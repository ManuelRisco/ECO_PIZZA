package com.ecopizza.catalog.application.service;

import com.ecopizza.catalog.application.usecase.extra.ExtraManagementService;
import com.ecopizza.catalog.domain.model.Extra;
import com.ecopizza.catalog.domain.port.out.ExtraRepositoryPort;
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

@DisplayName("Adicional.1: Gesti\u00f3n de Extras - Pruebas TDD")
class ExtraServiceTest {

    @Mock
    private ExtraRepositoryPort extraRepository;

    private ExtraManagementService extraService;

    private Extra extra;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        extraService = new ExtraManagementService(
                extraRepository, new DirectTransactionPort(), new NoOpCachePort());

        extra = new Extra();
        extra.setId(1);
        extra.setName("Queso Extra");
        extra.setPrice(new BigDecimal("2.50"));
    }

    @Test
    @DisplayName("Adicional.2: Listar extras")
    void testListarExtras() {
        List<Extra> list = new ArrayList<>();
        list.add(extra);
        when(extraRepository.findByDeletedAtIsNullOrderByDisplayOrderAsc()).thenReturn(list);

        List<Extra> resultado = extraService.listarExtras();

        assertEquals(1, resultado.size());
        verify(extraRepository, times(1)).findByDeletedAtIsNullOrderByDisplayOrderAsc();
    }

    @Test
    @DisplayName("Adicional.3: Crear extra")
    void testCrearExtra() {
        when(extraRepository.existsByName(extra.getName())).thenReturn(false);
        when(extraRepository.save(any(Extra.class))).thenReturn(extra);
        Extra resultado = extraService.crearExtra(extra);
        assertNotNull(resultado);
        verify(extraRepository, times(1)).save(extra);
    }

    @Test
    @DisplayName("Adicional.4: Obtener por ID")
    void testObtenerPorId() {
        when(extraRepository.findById(1)).thenReturn(Optional.of(extra));
        Optional<Extra> result = extraService.obtenerPorId(1);
        assertTrue(result.isPresent());
        verify(extraRepository, times(1)).findById(1);
    }

    @Test
    @DisplayName("Adicional.5: Actualizar Extra")
    void testActualizar() {
        when(extraRepository.findById(1)).thenReturn(Optional.of(extra));
        when(extraRepository.save(any(Extra.class))).thenReturn(extra);
        Extra result = extraService.actualizarExtra(1, extra);
        assertNotNull(result);
        verify(extraRepository, times(1)).findById(1);
        verify(extraRepository, times(1)).save(extra);
    }

    @Test
    @DisplayName("Adicional.6: Eliminar Extra")
    void testEliminar() {
        when(extraRepository.findById(1)).thenReturn(Optional.of(extra));
        when(extraRepository.save(any(Extra.class))).thenReturn(extra);
        extraService.eliminarExtra(1);
        verify(extraRepository, times(1)).findById(1);
        verify(extraRepository, times(1)).save(extra);
    }

    @Test
    @DisplayName("Adicional.7: Restaurar Extra soft-deleted")
    void testRestaurar() {
        extra.setDeletedAt(LocalDateTime.now());
        when(extraRepository.findById(1)).thenReturn(Optional.of(extra));
        when(extraRepository.save(any(Extra.class))).thenReturn(extra);

        boolean result = extraService.restaurarExtra(1);

        assertTrue(result);
        assertNull(extra.getDeletedAt());
        assertTrue(extra.getIsAvailable());
        verify(extraRepository, times(1)).findById(1);
        verify(extraRepository, times(1)).save(extra);
    }
}
