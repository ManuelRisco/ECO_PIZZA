package com.ecopizza.identity.domain;

import com.ecopizza.identity.domain.model.Address;
import com.ecopizza.identity.domain.model.AuditLog;
import com.ecopizza.identity.domain.model.SessionLog;
import com.ecopizza.identity.domain.model.Usuario;
import com.ecopizza.identity.domain.patterns.comportamiento.EmailValidationStrategy;
import com.ecopizza.identity.domain.patterns.comportamiento.PasswordValidationStrategy;
import com.ecopizza.identity.domain.patterns.comportamiento.UsuarioValidator;
import com.ecopizza.identity.domain.patterns.creacionales.UsuarioFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Identity Domain - Pruebas puras de agregados, sesiones, auditor\u00eda y patrones DDD")
class IdentityDomainTest {

    @Test
    @DisplayName("Usuario gestiona bloqueo tras 5 intentos fallidos, refresh token, roles y soft delete")
    void usuarioBehaviorAndSecurityInvariants() {
        Usuario user = UsuarioFactory.crearCliente("cliente@ecopizza.pe", "Secret123", "Carlos Ruiz");
        assertEquals(Usuario.Role.CUSTOMER, user.getRole());
        assertTrue(user.isActive());
        assertEquals("Carlos Ruiz", user.displayName());

        for (int i = 0; i < 4; i++) {
            user.incrementLoginAttempts();
            assertFalse(user.isAccountLocked());
        }
        user.incrementLoginAttempts();
        assertTrue(user.isAccountLocked());

        user.applySessionData("rt-123", LocalDateTime.now().plusDays(1), true);
        assertFalse(user.isAccountLocked());
        assertTrue(user.isRefreshTokenValid());
        assertNotNull(user.getLastLogin());

        int initialVersion = user.getTokenVersion();
        user.changeRole(Usuario.Role.ADMIN);
        assertEquals(Usuario.Role.ADMIN, user.getRole());
        assertEquals(initialVersion + 1, user.getTokenVersion());
        assertFalse(user.isRefreshTokenValid());

        user.changePasswordHash("newHash", true);
        assertEquals("newHash", user.getPasswordHash());
        assertEquals(initialVersion + 2, user.getTokenVersion());

        user.linkGoogleAccount();
        assertTrue(Boolean.TRUE.equals(user.getGoogleLinked()));
        assertEquals("GOOGLE", user.getAuthProvider());

        user.softDelete();
        assertFalse(user.isActive());
        user.reactivate();
        assertTrue(user.isActive());
    }

    @Test
    @DisplayName("UsuarioValidator aplica estrategias de validaci\u00f3n sobre dominio puro")
    void usuarioValidatorStrategies() {
        UsuarioValidator validator = new UsuarioValidator();
        validator.addStrategy(new EmailValidationStrategy());
        validator.addStrategy(new PasswordValidationStrategy());

        Usuario invalid = new Usuario();
        invalid.setEmail("invalido");
        invalid.setPasswordHash("123");
        assertFalse(validator.validate(invalid).isValid());
        assertEquals(2, validator.validate(invalid).getErrors().size());

        Usuario valid = UsuarioFactory.crearAdministrador("admin@ecopizza.pe", "AdminPass123", "Admin");
        assertTrue(validator.validate(valid).isValid());
    }

    @Test
    @DisplayName("Address normaliza espacios, genera firma de deduplicaci\u00f3n y formato SUNAT")
    void addressNormalizationAndFormatting() {
        Address addr = new Address();
        addr.setUserId(12);
        addr.setLine1("  Av.   Larco   450 ");
        addr.setDistrict(" Miraflores ");
        addr.setCity(null);
        addr.setReference("   ");
        addr.normalizeFields();

        assertEquals("Av. Larco 450", addr.getLine1());
        assertEquals("Lima", addr.getCity());
        assertNull(addr.getReference());
        assertFalse(addr.getIsDefault());
        assertTrue(addr.belongsTo(12));
        assertEquals("av. larco 450|lima|miraflores", addr.normalizedSignature());
        assertEquals("AV. LARCO 450, MIRAFLORES, LIMA", addr.toFormattedUpperText());

        addr.softDelete();
        assertFalse(addr.isActive());
    }

    @Test
    @DisplayName("AuditLog y SessionLog gestionan IPs, navegadores y ciclo de vida")
    void auditAndSessionLogs() {
        assertEquals("190.12.0.1", AuditLog.normalizeIp(" 190.12.0.1 , 10.0.0.1 "));

        AuditLog audit = AuditLog.builder()
                .userId(7)
                .actionType(AuditLog.ActionType.LOGIN)
                .description("Inicio de sesi\u00f3n")
                .build();
        assertEquals(AuditLog.Status.SUCCESS, audit.getStatus());
        assertNotNull(audit.getCreatedAt());

        SessionLog session = SessionLog.start(7, "jwt-token", "190.12.0.1, 10.0.0.2",
                "Mozilla/5.0 (iPhone; CPU iPhone OS) AppleWebKit Chrome/120.0 Mobile");
        assertEquals("Mobile", session.getDeviceType());
        assertEquals("Chrome", session.getBrowser());
        assertEquals("190.12.0.1", session.getIpAddress());
        assertTrue(session.isCurrentlyActive());

        session.endSession(SessionLog.LogoutReason.MANUAL);
        assertFalse(session.isCurrentlyActive());
        assertEquals(SessionLog.LogoutReason.MANUAL, session.getLogoutReason());

        assertThrows(IllegalArgumentException.class,
                () -> SessionLog.start(7, " ", "127.0.0.1", "Mozilla"));
    }
}
