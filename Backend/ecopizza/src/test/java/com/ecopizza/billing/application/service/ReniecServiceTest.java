package com.ecopizza.billing.application.service;

import com.ecopizza.billing.application.dto.DniLookupDTO;
import com.ecopizza.billing.application.port.in.IdentityDocumentLookupUseCase;
import com.ecopizza.billing.application.port.out.BillingCustomerPort;
import com.ecopizza.billing.application.port.out.DniExternalProviderPort;
import com.ecopizza.billing.application.port.out.IdentityDocumentCachePort;
import com.ecopizza.billing.application.port.out.RucExternalProviderPort;
import com.ecopizza.billing.application.usecase.identitylookup.LookupIdentityDocumentUseCase;
import com.ecopizza.identity.domain.model.Usuario;
import com.ecopizza.shared.DirectTransactionPort;
import com.ecopizza.shared.domain.port.out.CachePort;
import com.ecopizza.shared.exception.BadRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("IdentityDocumentLookupUseCase - Pruebas unitarias de consulta y configuración de DNI")
class ReniecServiceTest {

    @Mock
    private BillingCustomerPort customerPort;

    @Mock
    private DniExternalProviderPort dniExternalProvider;

    @Mock
    private RucExternalProviderPort rucExternalProvider;

    @Mock
    private IdentityDocumentCachePort documentCachePort;

    @Mock
    private CachePort cachePort;

    private IdentityDocumentLookupUseCase identityLookupUseCase;

    @BeforeEach
    void setUp() {
        identityLookupUseCase = new LookupIdentityDocumentUseCase(
                customerPort,
                dniExternalProvider,
                rucExternalProvider,
                documentCachePort,
                new DirectTransactionPort(),
                cachePort);
    }

    @Test
    @DisplayName("Debe rechazar DNI inválido con menos o más de 8 dígitos")
    void consultarDniInvalido() {
        assertThrows(BadRequestException.class, () -> identityLookupUseCase.consultarDni("1234"));
        assertThrows(BadRequestException.class, () -> identityLookupUseCase.consultarDni("ABCDEFGH"));
        assertThrows(BadRequestException.class, () -> identityLookupUseCase.consultarDni(null));
    }

    @Test
    @DisplayName("Debe devolver DNI desde caché SQL y luego desde caché en memoria")
    void consultarDniDesdeCache() {
        DniLookupDTO cached = new DniLookupDTO(
                "76949746",
                "MANUEL FABRIZZIO",
                "RISCO",
                "GIL",
                "MANUEL FABRIZZIO RISCO GIL",
                "CACHE_RENIEC"
        );
        when(documentCachePort.findDniInDbCache("76949746")).thenReturn(Optional.of(cached));

        DniLookupDTO first = identityLookupUseCase.consultarDni(" 76949746 ");
        DniLookupDTO second = identityLookupUseCase.consultarDni("76949746");

        assertEquals("76949746", first.dni());
        assertEquals("MANUEL FABRIZZIO RISCO GIL", first.nombreCompleto());
        assertEquals("CACHE_RENIEC", first.source());
        assertSame(first, second);
        verify(documentCachePort, times(1)).findDniInDbCache("76949746");
        verifyNoInteractions(dniExternalProvider);
    }

    @Test
    @DisplayName("Debe guardar DNI, verificación de edad y nombre sin conflictos")
    void configurarDniUsuarioExitoso() {
        Usuario user = new Usuario();
        user.setId(5L);
        user.setName("Antiguo Nombre");

        when(customerPort.findCustomerById(5L)).thenReturn(Optional.of(user));
        when(customerPort.isNameUsedByOtherUser("Manuel Risco", 5L)).thenReturn(false);
        when(customerPort.saveCustomer(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        Usuario updated = identityLookupUseCase.configurarDniUsuario(5L, "76949746", true, "Manuel Risco");

        assertEquals("76949746", updated.getDni());
        assertTrue(Boolean.TRUE.equals(updated.getAgeVerified()));
        assertEquals("Manuel Risco", updated.getName());
        verify(customerPort).saveCustomer(user);
    }

    @Test
    @DisplayName("Debe exigir confirmación de mayoría de edad al configurar DNI")
    void configurarDniRequiereMayoriaEdad() {
        assertThrows(BadRequestException.class,
                () -> identityLookupUseCase.configurarDniUsuario(5L, "76949746", false, "Manuel"));
        verifyNoInteractions(customerPort);
    }
}
