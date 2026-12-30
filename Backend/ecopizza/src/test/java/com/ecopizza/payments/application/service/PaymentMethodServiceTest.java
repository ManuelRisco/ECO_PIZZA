package com.ecopizza.payments.application.service;

import com.ecopizza.payments.application.port.in.PaymentMethodManagementUseCase;
import com.ecopizza.payments.application.usecase.method.PaymentMethodManagementService;
import com.ecopizza.payments.domain.model.PaymentMethod;
import com.ecopizza.payments.domain.port.out.PaymentMethodRepositoryPort;
import com.ecopizza.payments.domain.port.out.PaymentRepositoryPort;
import com.ecopizza.shared.DirectTransactionPort;
import com.ecopizza.shared.NoOpCachePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Test de M\u00e9todos de Pago - Casos de Uso")
class PaymentMethodServiceTest {

    @Mock
    private PaymentMethodRepositoryPort repository;

    @Mock
    private PaymentRepositoryPort paymentRepository;

    private PaymentMethodManagementUseCase service;

    private PaymentMethod method;

    @BeforeEach
    void setUp() {
        service = new PaymentMethodManagementService(
                repository, paymentRepository, new DirectTransactionPort(), new NoOpCachePort());

        method = new PaymentMethod();
        method.setId(1);
        method.setName("Tarjeta de Cr\u00e9dito");
        method.setDescription("Visa / Mastercard");
        method.setActive(true);
        method.setDisplayOrder(1);
    }

    @Test
    @DisplayName("CU18 - Flujo Principal: Listar m\u00e9todos de pago activos [RF33]")
    void testListarMetodos() {
        when(repository.findByDeletedAtIsNullOrderByDisplayOrderAsc()).thenReturn(List.of(method));

        List<PaymentMethod> result = service.obtenerTodos();

        assertNotNull(result);
        assertFalse(result.isEmpty());
        assertEquals(1, result.size());
        verify(repository, times(1)).findByDeletedAtIsNullOrderByDisplayOrderAsc();
    }

    @Test
    @DisplayName("CU18 - Flujo Principal: Crear m\u00e9todo de pago [RF33]")
    void testCrearMetodo() {
        when(repository.findByName("Tarjeta de Cr\u00e9dito")).thenReturn(Optional.empty());
        when(repository.existsByDisplayOrderAndDeletedAtIsNull(1)).thenReturn(false);
        when(repository.save(any(PaymentMethod.class))).thenReturn(method);

        PaymentMethod result = service.crearMetodoPago(method);

        assertNotNull(result);
        assertEquals("Tarjeta de Cr\u00e9dito", result.getName());
        verify(repository, times(1)).save(method);
    }

    @Test
    @DisplayName("CU18 - Flujo Principal: Actualizar m\u00e9todo de pago [RF33, RF34]")
    void testActualizar() {
        when(repository.findById(1)).thenReturn(Optional.of(method));
        when(repository.save(any(PaymentMethod.class))).thenReturn(method);

        PaymentMethod result = service.actualizarMetodoPago(1, method);

        assertNotNull(result);
        verify(repository, times(1)).findById(1);
        verify(repository, times(1)).save(method);
    }

    @Test
    @DisplayName("CU18 - Flujo Principal: Eliminar m\u00e9todo de pago l\u00f3gicamente (Soft Delete) [RF33]")
    void testEliminar() {
        when(repository.findById(1)).thenReturn(Optional.of(method));
        when(repository.save(any(PaymentMethod.class))).thenReturn(method);

        boolean result = service.eliminarMetodoPago(1);

        assertTrue(result);
        assertNotNull(method.getDeletedAt());
        assertFalse(method.isActive());
        verify(repository, times(1)).findById(1);
        verify(repository, times(1)).save(method);
        verifyNoMoreInteractions(repository);
    }

    @Test
    @DisplayName("CU18 - Flujo Alternativo: Restaurar m\u00e9todo de pago soft-deleted [RF33]")
    void testRestaurar() {
        method.setDeletedAt(LocalDateTime.now());
        method.setActive(false);
        when(repository.findById(1)).thenReturn(Optional.of(method));
        when(repository.save(any(PaymentMethod.class))).thenReturn(method);

        boolean result = service.restaurarMetodoPago(1);

        assertTrue(result);
        assertNull(method.getDeletedAt());
        assertTrue(method.isActive());
        verify(repository, times(1)).findById(1);
        verify(repository, times(1)).save(method);
    }

    @Test
    @DisplayName("CU18 - A1: Error al guardar con datos incompletos (sin nombre)")
    void testCrearMetodoDatosIncompletos() {
        PaymentMethod metodoInvalido = new PaymentMethod();

        Exception exception = assertThrows(IllegalArgumentException.class,
                () -> service.crearMetodoPago(metodoInvalido));

        assertEquals("Debe ingresar un nombre v\u00e1lido.", exception.getMessage());
    }

    @Test
    @DisplayName("CU18 - A2: Error al intentar crear m\u00e9todo con nombre duplicado")
    void testCrearMetodoNombreDuplicado() {
        when(repository.findByName("Tarjeta de Cr\u00e9dito")).thenReturn(Optional.of(method));

        Exception exception = assertThrows(IllegalArgumentException.class,
                () -> service.crearMetodoPago(method));

        assertEquals("El m\u00e9todo de pago ya existe.", exception.getMessage());
    }
}
