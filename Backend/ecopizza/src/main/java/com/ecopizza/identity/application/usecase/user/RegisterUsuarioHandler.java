package com.ecopizza.identity.application.usecase.user;

import com.ecopizza.identity.domain.model.Usuario;
import com.ecopizza.identity.domain.patterns.comportamiento.EmailValidationStrategy;
import com.ecopizza.identity.domain.patterns.comportamiento.PasswordValidationStrategy;
import com.ecopizza.identity.domain.patterns.comportamiento.UsuarioValidator;
import com.ecopizza.identity.domain.patterns.creacionales.UsuarioFactory;
import com.ecopizza.identity.domain.port.out.UsuarioRepositoryPort;
import com.ecopizza.shared.domain.port.out.PasswordHasherPort;
import com.ecopizza.shared.domain.port.out.TransactionPort;

import java.util.Locale;

public class RegisterUsuarioHandler {

    private final UsuarioRepositoryPort usuarioRepositoryPort;
    private final PasswordHasherPort passwordHasher;
    private final TransactionPort transactionPort;
    private final UsuarioValidator validator;

    public RegisterUsuarioHandler(UsuarioRepositoryPort usuarioRepositoryPort,
                                  PasswordHasherPort passwordHasher,
                                  TransactionPort transactionPort) {
        this.usuarioRepositoryPort = usuarioRepositoryPort;
        this.passwordHasher = passwordHasher;
        this.transactionPort = transactionPort;
        this.validator = new UsuarioValidator();
        this.validator.addStrategy(new EmailValidationStrategy());
        this.validator.addStrategy(new PasswordValidationStrategy());
    }

    public String registrarUsuario(Usuario usuario) {
        return transactionPort.executeInTransaction(() -> {
            if (usuario.getEmail() != null) {
                usuario.setEmail(usuario.getEmail().trim().toLowerCase(Locale.ROOT));
            }
            if (usuario.getName() != null) {
                usuario.setName(usuario.getName().trim());
            }
            if (usuario.getDni() != null && !usuario.getDni().trim().isEmpty()) {
                String cleanDni = usuario.getDni().trim();
                if (!cleanDni.matches("^\\d{8}$")) {
                    return "El DNI debe contener exactamente 8 d\u00edgitos num\u00e9ricos.";
                }
                if (!Boolean.TRUE.equals(usuario.getAgeVerified())) {
                    return "Debes confirmar que eres mayor de 18 a\u00f1os y titular del DNI ingresado.";
                }
                usuario.setDni(cleanDni);
                usuario.setAgeVerified(true);
            } else {
                usuario.setDni(null);
                usuario.setAgeVerified(false);
            }
            if (usuario.getTokenVersion() == null) {
                usuario.setTokenVersion(1);
            }
            if (usuario.getLoginAttempts() == null) {
                usuario.setLoginAttempts(0);
            }

            UsuarioValidator.ValidationResult validationResult = validator.validate(usuario);
            if (!validationResult.isValid()) {
                return "Errores de validaci\u00f3n: " + String.join(", ", validationResult.getErrors());
            }

            if (usuarioRepositoryPort.existsByEmail(usuario.getEmail())) {
                return "El correo ya se encuentra registrado.";
            }

            if (usuarioRepositoryPort.existsByName(usuario.getName())) {
                return "El nombre de usuario ya se encuentra registrado.";
            }

            usuario.setPasswordHash(passwordHasher.encode(usuario.getPasswordHash()));
            Usuario guardado = usuarioRepositoryPort.saveAndFlush(usuario);
            if (guardado.getId() == null) {
                throw new IllegalStateException("No se pudo crear el usuario en la base de datos");
            }
            return "\u00a1Acabas de registrarte con \u00e9xito!";
        });
    }

    public String registrarCliente(String email, String password, String name, String phone) {
        Usuario cliente = UsuarioFactory.crearCliente(email, password, name);
        if (phone != null && !phone.trim().isEmpty()) {
            cliente.setPhone(phone);
        }
        return registrarUsuario(cliente);
    }

    public String registrarAdministrador(String email, String password, String name) {
        Usuario admin = UsuarioFactory.crearAdministrador(email, password, name);
        return registrarUsuario(admin);
    }
}
