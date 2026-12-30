package com.ecopizza.identity.application.usecase.google;

import com.ecopizza.identity.application.dto.GoogleAuthRequestDTO;
import com.ecopizza.identity.application.dto.GoogleAuthResultDTO;
import com.ecopizza.identity.application.dto.GoogleConfigDTO;
import com.ecopizza.identity.application.dto.GoogleIdentityPayloadDTO;
import com.ecopizza.identity.application.port.out.GoogleIdentityProviderPort;
import com.ecopizza.identity.domain.model.Usuario;
import com.ecopizza.identity.domain.port.out.UsuarioRepositoryPort;
import com.ecopizza.shared.domain.port.out.CachePort;
import com.ecopizza.shared.domain.port.out.PasswordHasherPort;
import com.ecopizza.shared.domain.port.out.TransactionPort;
import com.ecopizza.shared.exception.BadRequestException;
import com.ecopizza.shared.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

public class GoogleAuthHandler {

    private static final Logger log = LoggerFactory.getLogger(GoogleAuthHandler.class);

    private final UsuarioRepositoryPort usuarioRepositoryPort;
    private final GoogleIdentityProviderPort googleIdentityProvider;
    private final PasswordHasherPort passwordHasher;
    private final TransactionPort transactionPort;
    private final CachePort cachePort;

    public GoogleAuthHandler(UsuarioRepositoryPort usuarioRepositoryPort,
                             GoogleIdentityProviderPort googleIdentityProvider,
                             PasswordHasherPort passwordHasher,
                             TransactionPort transactionPort,
                             CachePort cachePort) {
        this.usuarioRepositoryPort = usuarioRepositoryPort;
        this.googleIdentityProvider = googleIdentityProvider;
        this.passwordHasher = passwordHasher;
        this.transactionPort = transactionPort;
        this.cachePort = cachePort;
    }

    public GoogleConfigDTO obtenerConfiguracionGoogle() {
        return googleIdentityProvider.getPublicConfig();
    }

    public GoogleAuthResultDTO autenticarConGoogle(GoogleAuthRequestDTO payload) {
        if (payload == null) {
            throw new BadRequestException("Datos de autenticaci\u00f3n de Google incompletos.");
        }

        GoogleIdentityPayloadDTO googleUser = resolveGoogleUser(payload);
        if (!googleUser.verified() || googleUser.email() == null || googleUser.email().isBlank()) {
            throw new BadRequestException("La cuenta de Google no posee un correo electr\u00f3nico verificado.");
        }

        String email = googleUser.email().trim().toLowerCase(Locale.ROOT);
        GoogleAuthResultDTO result = transactionPort.executeInTransaction(() -> {
            Optional<Usuario> existenteOpt = usuarioRepositoryPort.findByEmail(email);

            if (existenteOpt.isPresent()) {
                Usuario existente = existenteOpt.get();
                if (!existente.isActive()) {
                    throw new BadRequestException("Su cuenta se encuentra inactiva. Contacte al administrador.");
                }
                existente.linkGoogleAccount();
                if (existente.getPasswordSet() == null) {
                    existente.setPasswordSet(true);
                }
                existente.resetLoginAttempts();
                existente.setLastLogin(LocalDateTime.now());
                Usuario guardado = usuarioRepositoryPort.saveAndFlush(existente);
                return new GoogleAuthResultDTO(guardado, false);
            }

            Usuario nuevo = new Usuario();
            nuevo.setEmail(email);
            nuevo.setRole(Usuario.Role.CUSTOMER);
            nuevo.setName(resolveUniqueUserName(googleUser.name(), email));
            nuevo.setPasswordHash(passwordHasher.encode("GoogleOAuth#" + UUID.randomUUID()));
            nuevo.linkGoogleAccount();
            nuevo.setPasswordSet(false);
            nuevo.setTokenVersion(1);
            nuevo.setLoginAttempts(0);
            nuevo.setLastLogin(LocalDateTime.now());

            Usuario creado = usuarioRepositoryPort.saveAndFlush(nuevo);
            log.info("Nuevo usuario registrado autom\u00e1ticamente mediante Google OAuth: {}", email);
            return new GoogleAuthResultDTO(creado, true);
        });
        cachePort.evictAll("users");
        return result;
    }

    public Usuario definirPasswordCuentaGoogle(Long userId, String newPassword) {
        if (userId == null) {
            throw new BadRequestException("Usuario no identificado.");
        }
        if (newPassword == null || newPassword.length() < 6 || newPassword.length() > 20) {
            throw new BadRequestException("La contrase\u00f1a debe tener entre 6 y 20 caracteres.");
        }

        Usuario saved = transactionPort.executeInTransaction(() -> {
            Usuario usuario = usuarioRepositoryPort.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado."));
            if (!usuario.isActive()) {
                throw new BadRequestException("Usuario inactivo.");
            }
            usuario.changePasswordHash(passwordHasher.encode(newPassword), false);
            usuario.resetLoginAttempts();
            return usuarioRepositoryPort.saveAndFlush(usuario);
        });
        cachePort.evictAll("users");
        return saved;
    }

    public Usuario vincularCuentaConGoogle(Long userId, GoogleAuthRequestDTO payload) {
        if (userId == null) {
            throw new BadRequestException("Usuario no identificado.");
        }
        Usuario saved = transactionPort.executeInTransaction(() -> {
            Usuario usuario = usuarioRepositoryPort.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado."));
            if (!usuario.isActive()) {
                throw new BadRequestException("La cuenta se encuentra inactiva.");
            }

            if (payload != null) {
                String idToken = firstNonBlank(payload.credential(), payload.idToken());
                String accessToken = payload.accessToken();
                GoogleIdentityPayloadDTO googleUser = null;
                if (idToken != null && !idToken.isBlank()) {
                    googleUser = googleIdentityProvider.verifyIdToken(idToken.trim());
                } else if (accessToken != null && !accessToken.isBlank()) {
                    googleUser = googleIdentityProvider.verifyAccessToken(accessToken.trim());
                }
                if (googleUser != null && googleUser.email() != null && !googleUser.email().isBlank()) {
                    String gEmail = googleUser.email().trim().toLowerCase(Locale.ROOT);
                    if (!gEmail.equalsIgnoreCase(usuario.getEmail())) {
                        throw new BadRequestException(
                                "El correo de Google (" + gEmail + ") debe coincidir con el correo de tu perfil (" + usuario.getEmail() + ").");
                    }
                }
            }

            usuario.linkGoogleAccount();
            return usuarioRepositoryPort.saveAndFlush(usuario);
        });
        cachePort.evictAll("users");
        return saved;
    }

    private GoogleIdentityPayloadDTO resolveGoogleUser(GoogleAuthRequestDTO payload) {
        String idToken = firstNonBlank(payload.credential(), payload.idToken());
        String accessToken = payload.accessToken();
        String directEmail = payload.email();
        String directName = payload.name();

        if (idToken != null && !idToken.isBlank()) {
            return googleIdentityProvider.verifyIdToken(idToken.trim());
        } else if (accessToken != null && !accessToken.isBlank()) {
            return googleIdentityProvider.verifyAccessToken(accessToken.trim());
        } else if (googleIdentityProvider.isDevModeAvailable() && directEmail != null && !directEmail.isBlank()) {
            String normalized = directEmail.trim().toLowerCase(Locale.ROOT);
            if (!normalized.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
                throw new BadRequestException("Seleccione o ingrese un correo de Google v\u00e1lido.");
            }
            String resolvedName = (directName != null && !directName.isBlank())
                    ? directName.trim()
                    : deriveDisplayNameFromEmail(normalized);
            return new GoogleIdentityPayloadDTO(normalized, resolvedName, "google-local-" + normalized, true);
        }
        throw new BadRequestException("No se recibi\u00f3 un token de Google v\u00e1lido.");
    }

    private String resolveUniqueUserName(String rawName, String email) {
        String base = (rawName != null && !rawName.isBlank()) ? rawName.trim() : deriveDisplayNameFromEmail(email);
        base = base.replaceAll("[^a-zA-Z\u00e1\u00e9\u00ed\u00f3\u00fa\u00c1\u00c9\u00cd\u00d3\u00da\u00f1\u00d1\\s]", "").trim();
        if (base.length() < 4) {
            base = base + " Usuario";
        }
        if (base.length() > 45) {
            base = base.substring(0, 45).trim();
        }
        String candidate = base;
        int suffix = 1;
        while (usuarioRepositoryPort.existsByName(candidate)) {
            candidate = base + " " + suffix;
            suffix++;
        }
        return candidate;
    }

    private String deriveDisplayNameFromEmail(String email) {
        if (email == null || !email.contains("@")) {
            return "Usuario Google";
        }
        String local = email.substring(0, email.indexOf('@'))
                .replace('.', ' ')
                .replace('_', ' ')
                .replace('-', ' ')
                .replaceAll("\\d+", " ")
                .trim();
        if (local.isBlank()) {
            return "Usuario Google";
        }
        String[] parts = local.split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (!p.isEmpty()) {
                if (sb.length() > 0) sb.append(' ');
                sb.append(Character.toUpperCase(p.charAt(0)));
                if (p.length() > 1) {
                    sb.append(p.substring(1).toLowerCase(Locale.ROOT));
                }
            }
        }
        String result = sb.toString().trim();
        return result.length() >= 4 ? result : result + " Google";
    }

    private String firstNonBlank(String a, String b) {
        if (a != null && !a.isBlank()) return a;
        if (b != null && !b.isBlank()) return b;
        return null;
    }
}
