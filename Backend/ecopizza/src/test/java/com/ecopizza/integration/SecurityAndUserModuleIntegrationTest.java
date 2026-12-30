package com.ecopizza.integration;

import com.ecopizza.identity.application.port.in.SessionLogUseCase;
import com.ecopizza.identity.application.port.in.UsuarioManagementUseCase;
import com.ecopizza.identity.domain.model.SessionLog;
import com.ecopizza.identity.domain.model.Usuario;
import com.ecopizza.identity.domain.port.out.SessionLogRepositoryPort;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
@DisplayName("Test de Integraci\u00f3n del M\u00f3dulo 1: Seguridad, Usuarios y Sesiones")
public class SecurityAndUserModuleIntegrationTest {

    @Autowired
    private UsuarioManagementUseCase usuarioService;

    @Autowired
    private SessionLogUseCase sessionLogService;

    @Autowired
    private SessionLogRepositoryPort sessionLogRepository;

    @Test
    @DisplayName("Flujo completo: Registrar usuario con factory/estrategia, encriptar contrase\u00f1a, auditar sesi\u00f3n y verificar roles")
    void testSecurityAndUserFlow() {
        String testEmail = "test_modulo1_" + System.currentTimeMillis() + "@pizzahut.com";

        String msg = usuarioService.registrarCliente(testEmail, "PasswordSeguro123!", "Usuario Integracion", "987654321");
        assertTrue(msg.contains("\u00e9xito"), "El registro debe ser exitoso");

        Usuario guardado = usuarioService.obtenerPorEmail(testEmail).orElseThrow();

        assertNotNull(guardado.getId());
        assertEquals(Usuario.Role.CUSTOMER, guardado.getRole());
        assertTrue(guardado.getPasswordHash().startsWith("$2a$") || guardado.getPasswordHash().startsWith("$2b$"),
                "La contrase\u00f1a debe estar encriptada con BCrypt");

        String token = "test_token_" + System.currentTimeMillis();
        SessionLog sessionCreada = sessionLogService.crearSesion(
                guardado.getId().intValue(),
                token,
                "127.0.0.1",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) IntegrationTestBrowser"
        );
        assertNotNull(sessionCreada.getId());
        assertEquals(guardado.getId().intValue(), sessionCreada.getUserId());
        assertTrue(sessionCreada.getIsActive());

        sessionLogService.cerrarSesion(token, SessionLog.LogoutReason.MANUAL);

        SessionLog finalSession = sessionLogRepository.findById(sessionCreada.getId()).orElseThrow();
        assertNotNull(finalSession.getLogoutTime());
        assertFalse(finalSession.getIsActive());
        assertEquals(SessionLog.LogoutReason.MANUAL, finalSession.getLogoutReason());
    }
}
