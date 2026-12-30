package com.ecopizza.identity.application.port.in;

import com.ecopizza.identity.application.dto.GoogleAuthRequestDTO;
import com.ecopizza.identity.application.dto.GoogleAuthResultDTO;
import com.ecopizza.identity.application.dto.GoogleConfigDTO;
import com.ecopizza.identity.application.dto.PasswordResetRequestResultDTO;
import com.ecopizza.identity.domain.model.Usuario;

public interface AuthRecoveryAndGoogleUseCase {

    GoogleConfigDTO obtenerConfiguracionGoogle();

    PasswordResetRequestResultDTO solicitarRecuperacionPassword(String rawEmail);

    boolean verificarCodigoRecuperacion(String rawEmail, String rawCode);

    Usuario confirmarRecuperacionPassword(String rawEmail, String rawCode, String newPassword);

    GoogleAuthResultDTO autenticarConGoogle(GoogleAuthRequestDTO payload);

    Usuario definirPasswordCuentaGoogle(Long userId, String newPassword);

    Usuario vincularCuentaConGoogle(Long userId, GoogleAuthRequestDTO payload);
}
