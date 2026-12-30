package com.ecopizza.identity.application.usecase.recovery;

import com.ecopizza.identity.application.dto.PasswordResetRequestResultDTO;
import com.ecopizza.identity.application.port.out.PasswordResetOtpStorePort;
import com.ecopizza.identity.domain.model.Usuario;
import com.ecopizza.identity.domain.port.out.UsuarioRepositoryPort;
import com.ecopizza.notifications.application.port.in.OrderNotificationUseCase;
import com.ecopizza.shared.domain.port.out.CachePort;
import com.ecopizza.shared.domain.port.out.PasswordHasherPort;
import com.ecopizza.shared.domain.port.out.TransactionPort;
import com.ecopizza.shared.exception.BadRequestException;
import com.ecopizza.shared.exception.ResourceNotFoundException;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Locale;

public class PasswordRecoveryHandler {

    private static final int OTP_EXPIRATION_MINUTES = 15;

    private final UsuarioRepositoryPort usuarioRepositoryPort;
    private final OrderNotificationUseCase orderNotificationUseCase;
    private final PasswordResetOtpStorePort otpStorePort;
    private final PasswordHasherPort passwordHasher;
    private final TransactionPort transactionPort;
    private final CachePort cachePort;
    private final SecureRandom secureRandom = new SecureRandom();

    public PasswordRecoveryHandler(UsuarioRepositoryPort usuarioRepositoryPort,
                                   OrderNotificationUseCase orderNotificationUseCase,
                                   PasswordResetOtpStorePort otpStorePort,
                                   PasswordHasherPort passwordHasher,
                                   TransactionPort transactionPort,
                                   CachePort cachePort) {
        this.usuarioRepositoryPort = usuarioRepositoryPort;
        this.orderNotificationUseCase = orderNotificationUseCase;
        this.otpStorePort = otpStorePort;
        this.passwordHasher = passwordHasher;
        this.transactionPort = transactionPort;
        this.cachePort = cachePort;
    }

    public PasswordResetRequestResultDTO solicitarRecuperacionPassword(String rawEmail) {
        if (rawEmail == null || rawEmail.isBlank()) {
            throw new BadRequestException("Ingrese el correo electr\u00f3nico de su cuenta.");
        }
        String normalizedEmail = rawEmail.trim().toLowerCase(Locale.ROOT);
        record ResetTokenRequest(String email, String name, String otpCode) {}

        ResetTokenRequest tokenReq = transactionPort.executeInTransaction(() -> {
            Usuario usuario = usuarioRepositoryPort.findByEmail(normalizedEmail)
                    .orElseThrow(() -> new ResourceNotFoundException("El correo ingresado no se encuentra registrado en el sistema."));

            if (!usuario.isActive()) {
                throw new BadRequestException("Esta cuenta se encuentra inactiva. Contacte al administrador.");
            }

            String otpCode = String.format("%06d", secureRandom.nextInt(1_000_000));
            String codeHash = passwordHasher.encode(otpCode);
            LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(OTP_EXPIRATION_MINUTES);

            otpStorePort.storeOtp(usuario.getId(), normalizedEmail, codeHash, expiresAt);
            return new ResetTokenRequest(usuario.getEmail(), usuario.getName(), otpCode);
        });

        boolean sent = orderNotificationUseCase.sendPasswordResetEmail(
                tokenReq.email(),
                tokenReq.name(),
                tokenReq.otpCode(),
                OTP_EXPIRATION_MINUTES
        );

        String masked = maskEmail(normalizedEmail);
        String msg = sent
                ? "Enviamos un c\u00f3digo de 6 d\u00edgitos a " + masked + ". Revisa tu bandeja de entrada."
                : "Se gener\u00f3 la solicitud de recuperaci\u00f3n para " + masked + ".";

        return new PasswordResetRequestResultDTO(sent, masked, OTP_EXPIRATION_MINUTES, msg);
    }

    public boolean verificarCodigoRecuperacion(String rawEmail, String rawCode) {
        if (rawEmail == null || rawEmail.isBlank() || rawCode == null || rawCode.isBlank()) {
            throw new BadRequestException("Debe proporcionar su correo y el c\u00f3digo de 6 d\u00edgitos.");
        }
        String normalizedEmail = rawEmail.trim().toLowerCase(Locale.ROOT);
        String code = rawCode.trim();
        if (!code.matches("^\\d{6}$")) {
            throw new BadRequestException("El c\u00f3digo de verificaci\u00f3n debe tener exactamente 6 d\u00edgitos num\u00e9ricos.");
        }

        otpStorePort.validateOtp(normalizedEmail, code, false, passwordHasher::matches);
        return true;
    }

    public Usuario confirmarRecuperacionPassword(String rawEmail, String rawCode, String newPassword) {
        if (rawEmail == null || rawEmail.isBlank() || rawCode == null || rawCode.isBlank()) {
            throw new BadRequestException("Debe completar el correo y el c\u00f3digo de verificaci\u00f3n.");
        }
        if (newPassword == null || newPassword.length() < 6 || newPassword.length() > 20) {
            throw new BadRequestException("La nueva contrase\u00f1a debe tener entre 6 y 20 caracteres.");
        }

        String normalizedEmail = rawEmail.trim().toLowerCase(Locale.ROOT);
        String code = rawCode.trim();
        if (!code.matches("^\\d{6}$")) {
            throw new BadRequestException("El c\u00f3digo de verificaci\u00f3n debe tener 6 d\u00edgitos.");
        }

        Usuario actualizado = transactionPort.executeInTransaction(() -> {
            Usuario usuario = usuarioRepositoryPort.findByEmail(normalizedEmail)
                    .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado."));

            if (!usuario.isActive()) {
                throw new BadRequestException("Usuario inactivo. Contacte al administrador.");
            }

            otpStorePort.validateOtp(normalizedEmail, code, true, passwordHasher::matches);

            usuario.changePasswordHash(passwordHasher.encode(newPassword), true);
            usuario.resetLoginAttempts();
            return usuarioRepositoryPort.saveAndFlush(usuario);
        });
        cachePort.evictAll("users");
        orderNotificationUseCase.sendPasswordChangedConfirmationEmailAsync(actualizado.getEmail(), actualizado.getName());
        return actualizado;
    }

    private String maskEmail(String email) {
        if (email == null || !email.contains("@")) {
            return "***";
        }
        int atIdx = email.indexOf('@');
        String local = email.substring(0, atIdx);
        String domain = email.substring(atIdx);
        if (local.length() <= 2) {
            return local.charAt(0) + "***" + domain;
        }
        return local.substring(0, 2) + "***" + local.charAt(local.length() - 1) + domain;
    }
}
