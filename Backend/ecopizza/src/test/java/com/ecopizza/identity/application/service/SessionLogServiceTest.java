package com.ecopizza.identity.application.service;

import com.ecopizza.identity.application.port.in.SessionLogUseCase;
import com.ecopizza.identity.application.usecase.session.SessionLogServiceImpl;
import com.ecopizza.identity.domain.model.SessionLog;
import com.ecopizza.identity.domain.port.out.SessionLogRepositoryPort;
import com.ecopizza.identity.domain.port.out.UsuarioRepositoryPort;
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

@DisplayName("CU02/CU03: Gesti\u00f3n de Sesiones - Pruebas TDD")
class SessionLogServiceTest {

    @Mock
    private SessionLogRepositoryPort repository;

    @Mock
    private UsuarioRepositoryPort usuarioRepository;

    private SessionLogUseCase service;

    private SessionLog sessionLog;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        service = new SessionLogServiceImpl(repository, usuarioRepository, new DirectTransactionPort());
        sessionLog = new SessionLog();
        sessionLog.setId(1L);
        sessionLog.setUserId(1);
        sessionLog.setSessionToken("token123");
        sessionLog.setIsActive(true);
    }

    @Test
    @DisplayName("CU02 - Flujo Principal: Iniciar sesi\u00f3n y registrar token [RF03, RF04]")
    void testCrearSesionExitosa() {
        when(repository.save(any(SessionLog.class))).thenReturn(sessionLog);

        SessionLog resultado = service.crearSesion(1, "token123", "127.0.0.1", "Browser");

        assertNotNull(resultado);
        assertEquals("token123", resultado.getSessionToken());
        assertTrue(resultado.getIsActive());
        verify(repository, times(1)).save(any(SessionLog.class));
    }

    @Test
    @DisplayName("CU02 - A2: Intentar crear sesi\u00f3n con datos inv\u00e1lidos")
    void testCrearSesionInvalida() {
        assertThrows(IllegalArgumentException.class,
                () -> service.crearSesion(1, "   ", "127.0.0.1", "Browser"));
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("CU03 - Flujo Principal: Cerrar sesi\u00f3n e invalidar token [RF05, RF06]")
    void testCerrarSesion() {
        when(repository.findBySessionToken("token123")).thenReturn(Optional.of(sessionLog));

        service.cerrarSesion("token123", SessionLog.LogoutReason.MANUAL);

        verify(repository, times(1)).findBySessionToken("token123");
        assertFalse(sessionLog.getIsActive());
        assertNotNull(sessionLog.getLogoutTime());
        assertEquals(SessionLog.LogoutReason.MANUAL, sessionLog.getLogoutReason());
        verify(repository, times(1)).save(sessionLog);
    }

    @Test
    @DisplayName("CU03 - A1: Intentar cerrar sesi\u00f3n inexistente")
    void testCerrarSesionInexistente() {
        when(repository.findBySessionToken("token_invalido")).thenReturn(Optional.empty());

        service.cerrarSesion("token_invalido", SessionLog.LogoutReason.MANUAL);

        verify(repository, never()).save(any(SessionLog.class));
    }

    @Test
    @DisplayName("Adicional: Listar Sesiones Activas")
    void testListarSesionesActivas() {
        List<SessionLog> list = new ArrayList<>();
        list.add(sessionLog);
        when(repository.findTop100ByIsActiveTrueOrderByLoginTimeDesc()).thenReturn(list);

        List<SessionLog> resultado = service.listarSesionesActivas();

        assertEquals(1, resultado.size());
        verify(repository, times(1)).findTop100ByIsActiveTrueOrderByLoginTimeDesc();
    }
}
