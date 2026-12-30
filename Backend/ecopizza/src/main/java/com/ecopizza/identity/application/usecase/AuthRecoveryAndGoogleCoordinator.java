package com.ecopizza.identity.application.usecase;

import com.ecopizza.identity.application.dto.GoogleAuthRequestDTO;
import com.ecopizza.identity.application.dto.GoogleAuthResultDTO;
import com.ecopizza.identity.application.dto.GoogleConfigDTO;
import com.ecopizza.identity.application.dto.PasswordResetRequestResultDTO;
import com.ecopizza.identity.application.port.in.AuthRecoveryAndGoogleUseCase;
import com.ecopizza.identity.application.usecase.google.GoogleAuthHandler;
import com.ecopizza.identity.application.usecase.recovery.PasswordRecoveryHandler;
import com.ecopizza.identity.domain.model.Usuario;

public class AuthRecoveryAndGoogleCoordinator implements AuthRecoveryAndGoogleUseCase {

    private final PasswordRecoveryHandler passwordRecoveryHandler;
    private final GoogleAuthHandler googleAuthHandler;

    public AuthRecoveryAndGoogleCoordinator(PasswordRecoveryHandler passwordRecoveryHandler,
                                            GoogleAuthHandler googleAuthHandler) {
        this.passwordRecoveryHandler = passwordRecoveryHandler;
        this.googleAuthHandler = googleAuthHandler;
    }

    @Override
    public GoogleConfigDTO obtenerConfiguracionGoogle() {
        return googleAuthHandler.obtenerConfiguracionGoogle();
    }

    @Override
    public PasswordResetRequestResultDTO solicitarRecuperacionPassword(String rawEmail) {
        return passwordRecoveryHandler.solicitarRecuperacionPassword(rawEmail);
    }

    @Override
    public boolean verificarCodigoRecuperacion(String rawEmail, String rawCode) {
        return passwordRecoveryHandler.verificarCodigoRecuperacion(rawEmail, rawCode);
    }

    @Override
    public Usuario confirmarRecuperacionPassword(String rawEmail, String rawCode, String newPassword) {
        return passwordRecoveryHandler.confirmarRecuperacionPassword(rawEmail, rawCode, newPassword);
    }

    @Override
    public GoogleAuthResultDTO autenticarConGoogle(GoogleAuthRequestDTO payload) {
        return googleAuthHandler.autenticarConGoogle(payload);
    }

    @Override
    public Usuario definirPasswordCuentaGoogle(Long userId, String newPassword) {
        return googleAuthHandler.definirPasswordCuentaGoogle(userId, newPassword);
    }

    @Override
    public Usuario vincularCuentaConGoogle(Long userId, GoogleAuthRequestDTO payload) {
        return googleAuthHandler.vincularCuentaConGoogle(userId, payload);
    }
}
