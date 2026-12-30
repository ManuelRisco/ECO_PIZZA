package com.ecopizza.identity.infrastructure.in.web;

import com.ecopizza.shared.api.ApiResponse;
import com.ecopizza.identity.application.dto.GoogleAuthRequestDTO;
import com.ecopizza.identity.application.dto.GoogleAuthResponseDTO;
import com.ecopizza.identity.application.dto.GoogleAuthResultDTO;
import com.ecopizza.identity.application.dto.GoogleConfigDTO;
import com.ecopizza.identity.application.dto.PasswordResetConfirmRequestDTO;
import com.ecopizza.identity.application.dto.PasswordResetConfirmResponseDTO;
import com.ecopizza.identity.application.dto.PasswordResetRequestDTO;
import com.ecopizza.identity.application.dto.PasswordResetRequestResultDTO;
import com.ecopizza.identity.application.dto.PasswordResetVerifyRequestDTO;
import com.ecopizza.identity.application.dto.PasswordResetVerifyResponseDTO;
import com.ecopizza.identity.application.dto.SetPasswordRequestDTO;
import com.ecopizza.identity.application.dto.UsuarioDTO;
import com.ecopizza.shared.exception.BadRequestException;
import com.ecopizza.identity.application.mapper.UsuarioMapper;
import com.ecopizza.identity.domain.model.Usuario;
import com.ecopizza.shared.security.JwtTokenProvider;
import com.ecopizza.identity.application.port.in.AuditLogUseCase;
import com.ecopizza.identity.application.port.in.AuthRecoveryAndGoogleUseCase;
import com.ecopizza.identity.application.port.in.SessionLogUseCase;
import com.ecopizza.identity.application.port.in.UsuarioManagementUseCase;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api")
public class AuthRecoveryAndGoogleController {

    private final AuthRecoveryAndGoogleUseCase authRecoveryAndGoogleUseCase;
    private final UsuarioManagementUseCase usuarioService;
    private final JwtTokenProvider jwtTokenProvider;
    private final AuditLogUseCase auditLogService;
    private final SessionLogUseCase sessionLogService;
    private final UsuarioMapper usuarioMapper;

    public AuthRecoveryAndGoogleController(AuthRecoveryAndGoogleUseCase authRecoveryAndGoogleUseCase,
                                           UsuarioManagementUseCase usuarioService,
                                           JwtTokenProvider jwtTokenProvider,
                                           AuditLogUseCase auditLogService,
                                           SessionLogUseCase sessionLogService,
                                           UsuarioMapper usuarioMapper) {
        this.authRecoveryAndGoogleUseCase = authRecoveryAndGoogleUseCase;
        this.usuarioService = usuarioService;
        this.jwtTokenProvider = jwtTokenProvider;
        this.auditLogService = auditLogService;
        this.sessionLogService = sessionLogService;
        this.usuarioMapper = usuarioMapper;
    }

    @GetMapping("/auth/google/config")
    public ResponseEntity<ApiResponse<GoogleConfigDTO>> obtenerConfiguracionGoogle() {
        return ResponseEntity.ok(ApiResponse.success(
                authRecoveryAndGoogleUseCase.obtenerConfiguracionGoogle()
        ));
    }

    @PostMapping("/auth/google")
    public ResponseEntity<ApiResponse<GoogleAuthResponseDTO>> loginConGoogle(
            @RequestBody GoogleAuthRequestDTO payload,
            HttpServletRequest request) {

        GoogleAuthResultDTO result = authRecoveryAndGoogleUseCase.autenticarConGoogle(payload);
        Usuario user = result.usuario();

        String token = jwtTokenProvider.generateToken(
                user.getEmail(),
                user.getRole().name(),
                user.getName(),
                user.getId(),
                user.getTokenVersion()
        );
        String refreshToken = jwtTokenProvider.generateRefreshToken(
                user.getEmail(),
                user.getRole().name(),
                user.getName(),
                user.getId()
        );

        usuarioService.guardarDatosDeSesion(user.getId(), refreshToken, LocalDateTime.now().plusDays(7), true);

        if (result.newlyCreated()) {
            auditLogService.registrarCreacion(
                    user.getId().intValue(),
                    "Usuario",
                    user.getId().intValue(),
                    "Cuenta creada automáticamente con Google OAuth: " + user.getEmail()
            );
        }
        auditLogService.registrarLogin(user.getId().intValue(), obtenerIP(request), obtenerUserAgent(request));
        sessionLogService.crearSesion(user.getId().intValue(), token, obtenerIP(request), obtenerUserAgent(request));

        GoogleAuthResponseDTO responseDto = new GoogleAuthResponseDTO(
                token,
                refreshToken,
                usuarioMapper.toDto(user),
                result.newlyCreated(),
                Boolean.FALSE.equals(user.getPasswordSet())
        );

        return ResponseEntity.ok(ApiResponse.success(
                responseDto,
                "Inicio de sesión con Google exitoso. Bienvenido " + user.getName()
        ));
    }

    @PostMapping("/usuarios/me/vincular-google")
    public ResponseEntity<ApiResponse<UsuarioDTO>> vincularCuentaConGoogle(
            @RequestHeader("Authorization") String authHeader,
            @RequestBody(required = false) GoogleAuthRequestDTO payload) {

        String token = authHeader != null ? authHeader.replace("Bearer ", "").trim() : "";
        Long userId = jwtTokenProvider.getIdFromToken(token);
        if (userId == null) {
            throw new BadRequestException("Token inválido");
        }

        Usuario actualizado = authRecoveryAndGoogleUseCase.vincularCuentaConGoogle(userId, payload);
        return ResponseEntity.ok(ApiResponse.success(
                usuarioMapper.toDto(actualizado),
                "Cuenta vinculada con Google correctamente."
        ));
    }

    @PostMapping("/usuarios/me/definir-password")
    public ResponseEntity<ApiResponse<UsuarioDTO>> definirPasswordCuentaGoogle(
            @RequestHeader("Authorization") String authHeader,
            @RequestBody SetPasswordRequestDTO body,
            HttpServletRequest request) {

        String token = authHeader != null ? authHeader.replace("Bearer ", "").trim() : "";
        Long userId = jwtTokenProvider.getIdFromToken(token);
        if (userId == null) {
            throw new BadRequestException("Token inválido");
        }

        String nuevaPassword = body != null ? body.password() : null;
        Usuario actualizado = authRecoveryAndGoogleUseCase.definirPasswordCuentaGoogle(userId, nuevaPassword);
        auditLogService.registrarActualizacion(
                actualizado.getId().intValue(),
                "Usuario",
                actualizado.getId().intValue(),
                "{\"passwordSet\":false}",
                "{\"passwordSet\":true}",
                "Usuario definió contraseña para su cuenta de Google (" + obtenerIP(request) + ")"
        );
        return ResponseEntity.ok(ApiResponse.success(
                usuarioMapper.toDto(actualizado),
                "Contraseña configurada correctamente. Ahora también puedes iniciar sesión con tu correo y contraseña."
        ));
    }

    @PostMapping("/recuperar-password/solicitar")
    public ResponseEntity<ApiResponse<PasswordResetRequestResultDTO>> solicitarRecuperacionPassword(
            @RequestBody PasswordResetRequestDTO body,
            HttpServletRequest request) {

        String email = body != null ? body.email() : null;
        PasswordResetRequestResultDTO result = authRecoveryAndGoogleUseCase.solicitarRecuperacionPassword(email);

        return ResponseEntity.ok(ApiResponse.success(result, result.message()));
    }

    @PostMapping("/recuperar-password/verificar-codigo")
    public ResponseEntity<ApiResponse<PasswordResetVerifyResponseDTO>> verificarCodigoRecuperacion(
            @RequestBody PasswordResetVerifyRequestDTO body) {

        String email = body != null ? body.email() : null;
        String code = body != null ? body.code() : null;
        boolean valid = authRecoveryAndGoogleUseCase.verificarCodigoRecuperacion(email, code);

        return ResponseEntity.ok(ApiResponse.success(
                new PasswordResetVerifyResponseDTO(valid),
                "Código verificado correctamente."
        ));
    }

    @PostMapping("/recuperar-password/confirmar")
    public ResponseEntity<ApiResponse<PasswordResetConfirmResponseDTO>> confirmarRecuperacionPassword(
            @RequestBody PasswordResetConfirmRequestDTO body,
            HttpServletRequest request) {

        String email = body != null ? body.email() : null;
        String code = body != null ? body.code() : null;
        String newPassword = body != null ? body.newPassword() : null;

        Usuario actualizado = authRecoveryAndGoogleUseCase.confirmarRecuperacionPassword(email, code, newPassword);

        auditLogService.registrarActualizacion(
                actualizado.getId().intValue(),
                "Usuario",
                actualizado.getId().intValue(),
                "{\"password\":\"***\"}",
                "{\"password\":\"reset_by_otp\"}",
                "Contraseña restablecida mediante código OTP enviado al correo (" + obtenerIP(request) + ")"
        );

        return ResponseEntity.ok(ApiResponse.success(
                new PasswordResetConfirmResponseDTO(true, actualizado.getEmail()),
                "Tu contraseña ha sido restablecida con éxito. Ya puedes iniciar sesión."
        ));
    }

    private String obtenerIP(HttpServletRequest request) {
        String ip = request.getHeader("CF-Connecting-IP");
        if (ip == null || ip.isBlank() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Forwarded-For");
        }
        if (ip == null || ip.isBlank() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Real-IP");
        }
        if (ip == null || ip.isBlank() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        if (ip != null) {
            int commaIdx = ip.indexOf(',');
            if (commaIdx > 0) {
                ip = ip.substring(0, commaIdx);
            }
            ip = ip.trim();
            if (ip.length() > 45) {
                ip = ip.substring(0, 45);
            }
        }
        return ip;
    }

    private String obtenerUserAgent(HttpServletRequest request) {
        String userAgent = request.getHeader("User-Agent");
        return userAgent != null ? userAgent : "Unknown";
    }
}
