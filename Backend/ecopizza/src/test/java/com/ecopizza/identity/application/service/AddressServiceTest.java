package com.ecopizza.identity.application.service;

import com.ecopizza.identity.application.port.in.AddressManagementUseCase;
import com.ecopizza.identity.application.usecase.address.AddressManagementService;
import com.ecopizza.identity.domain.model.Address;
import com.ecopizza.identity.domain.port.out.AddressRepositoryPort;
import com.ecopizza.shared.DirectTransactionPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@DisplayName("Adicional.1: Gesti\u00f3n de Direcciones - Pruebas TDD")
class AddressServiceTest {

    @Mock
    private AddressRepositoryPort addressRepository;

    private AddressManagementUseCase addressService;

    private Address address;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        addressService = new AddressManagementService(addressRepository, new DirectTransactionPort());
        address = new Address();
        address.setId(1);
        address.setUserId(1);
        address.setLine1("Calle Falsa 123");
    }

    @Test
    @DisplayName("Adicional.2: Listar direcciones")
    void testListarAddresses() {
        List<Address> list = new ArrayList<>();
        list.add(address);
        when(addressRepository.findAll()).thenReturn(list);

        List<Address> resultado = addressService.listarAddresses();

        assertEquals(1, resultado.size());
        verify(addressRepository, times(1)).findAll();
    }

    @Test
    @DisplayName("Adicional.3: Crear direcci\u00f3n")
    void testCrearAddress() {
        when(addressRepository.save(any(Address.class))).thenReturn(address);
        Address resultado = addressService.crearAddress(address);
        assertNotNull(resultado);
        verify(addressRepository, times(1)).save(address);
    }

    @Test
    @DisplayName("Adicional.4: Obtener por ID")
    void testObtenerPorId() {
        when(addressRepository.findById(1)).thenReturn(Optional.of(address));
        Optional<Address> result = addressService.obtenerPorId(1);
        assertTrue(result.isPresent());
        verify(addressRepository, times(1)).findById(1);
    }

    @Test
    @DisplayName("Adicional.5: Actualizar Address")
    void testActualizarAddress() {
        when(addressRepository.existsById(1)).thenReturn(true);
        when(addressRepository.save(any(Address.class))).thenReturn(address);
        Address result = addressService.actualizarAddress(1, address);
        assertNotNull(result);
        verify(addressRepository, times(1)).existsById(1);
        verify(addressRepository, times(1)).save(address);
    }

    @Test
    @DisplayName("Adicional.6: Eliminar Address (Soft Delete)")
    void testEliminarAddress() {
        when(addressRepository.findById(1)).thenReturn(Optional.of(address));
        when(addressRepository.save(any(Address.class))).thenReturn(address);
        addressService.eliminarAddress(1);
        assertNotNull(address.getDeletedAt());
        verify(addressRepository, times(1)).findById(1);
        verify(addressRepository, times(1)).save(address);
        verifyNoMoreInteractions(addressRepository);
    }
}
