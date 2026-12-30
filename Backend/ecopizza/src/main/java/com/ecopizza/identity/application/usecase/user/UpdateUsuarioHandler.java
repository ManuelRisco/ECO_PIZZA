package com.ecopizza.identity.application.usecase.user;

import com.ecopizza.identity.domain.model.Usuario;
import com.ecopizza.identity.domain.port.out.UsuarioRepositoryPort;
import com.ecopizza.shared.domain.port.out.CachePort;
import com.ecopizza.shared.domain.port.out.PasswordHasherPort;
import com.ecopizza.shared.domain.port.out.TransactionPort;
import com.ecopizza.shared.exception.BadRequestException;

import java.util.List;
import java.util.Optional;

public class UpdateUsuarioHandler {

    private final UsuarioRepositoryPort usuarioRepositoryPort;
    private final PasswordHasherPort passwordHasher;
    private final TransactionPort transactionPort;
    private final CachePort cachePort;

    public UpdateUsuarioHandler(UsuarioRepositoryPort usuarioRepositoryPort,
                                PasswordHasherPort passwordHasher,
                                TransactionPort transactionPort,
                                CachePort cachePort) {
        this.usuarioRepositoryPort = usuarioRepositoryPort;
        this.passwordHasher = passwordHasher;
        this.transactionPort = transactionPort;
        this.cachePort = cachePort;
    }

    public Usuario actualizarUsuario(Long id, Usuario usuarioActualizado) {
        Usuario updated = transactionPort.executeInTransaction(() -> {
            Optional<Usuario> usuarioOpt = usuarioRepositoryPort.findById(id);
            if (usuarioOpt.isEmpty()) {
                return null;
            }
            Usuario usuario = usuarioOpt.get();

            if (!usuario.getEmail().equals(usuarioActualizado.getEmail()) &&
                    usuarioRepositoryPort.existsByEmail(usuarioActualizado.getEmail())) {
                throw new IllegalArgumentException("Ya existe un usuario con ese correo.");
            }

            List<Usuario> usuariosConNombre = usuarioRepositoryPort.findAll().stream()
                    .filter(u -> u.getName() != null && u.getName().equalsIgnoreCase(usuarioActualizado.getName()))
                    .filter(u -> !u.getId().equals(usuario.getId()))
                    .toList();
            if (!usuariosConNombre.isEmpty()) {
                throw new IllegalArgumentException("Ya existe un usuario con ese nombre y apellido.");
            }

            usuario.setEmail(usuarioActualizado.getEmail());
            usuario.setName(usuarioActualizado.getName());
            usuario.setPhone(usuarioActualizado.getPhone());

            applyDniUpdate(usuario, usuarioActualizado.getDni());
            applyRucUpdate(usuario, usuarioActualizado);

            usuario.changeRole(usuarioActualizado.getRole());

            String incomingPass = usuarioActualizado.getPasswordHash();
            if (incomingPass != null && !incomingPass.isEmpty()
                    && !incomingPass.startsWith("$2a$")
                    && !incomingPass.startsWith("$2b$")
                    && !incomingPass.startsWith("$2y$")) {
                usuario.changePasswordHash(passwordHasher.encode(incomingPass), true);
            }

            return usuarioRepositoryPort.save(usuario);
        });
        evictUserCache(id);
        return updated;
    }

    public Usuario actualizarPerfil(Long id, String name, String email, String phone) {
        return actualizarPerfil(id, name, email, phone, null, null);
    }

    public Usuario actualizarPerfil(Long id, String name, String email, String phone, String dni, Boolean ageVerified) {
        Usuario updated = transactionPort.executeInTransaction(() -> {
            Usuario usuario = usuarioRepositoryPort.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

            if (!usuario.getEmail().equals(email) && usuarioRepositoryPort.existsByEmail(email)) {
                throw new IllegalArgumentException("Ya existe un usuario con ese correo.");
            }

            usuario.setName(name);
            usuario.setEmail(email);
            usuario.setPhone(phone);

            if (dni != null) {
                String cleanDni = dni.trim();
                if (cleanDni.isEmpty()) {
                    usuario.setDni(null);
                    usuario.setAgeVerified(false);
                } else {
                    if (!cleanDni.matches("^\\d{8}$")) {
                        throw new IllegalArgumentException("El DNI debe contener exactamente 8 d\u00edgitos num\u00e9ricos.");
                    }
                    if (ageVerified != null && !ageVerified && !cleanDni.equals(usuario.getDni())) {
                        throw new IllegalArgumentException("Debes confirmar que eres mayor de 18 a\u00f1os y titular del DNI ingresado.");
                    }
                    usuario.setDni(cleanDni);
                    usuario.setAgeVerified(true);
                }
            }
            return usuarioRepositoryPort.save(usuario);
        });
        evictUserCache(id);
        return updated;
    }

    public boolean eliminarUsuario(Long id) {
        return softDeleteUser(id);
    }

    public boolean inactivarUsuario(Long id) {
        return softDeleteUser(id);
    }

    public boolean reactivarUsuario(Long id) {
        boolean result = transactionPort.executeInTransaction(() -> {
            Optional<Usuario> usuarioOpt = usuarioRepositoryPort.findById(id);
            if (usuarioOpt.isPresent()) {
                Usuario usuario = usuarioOpt.get();
                usuario.reactivate();
                usuarioRepositoryPort.save(usuario);
                return true;
            }
            return false;
        });
        evictUserCache(id);
        return result;
    }

    public boolean cambiarPassword(Long id, String nuevaPassword) {
        return cambiarPassword(id, null, nuevaPassword, true);
    }

    public boolean cambiarPassword(Long id, String currentPassword, String nuevaPassword,
                                   boolean skipCurrentPasswordCheck) {
        boolean result = transactionPort.executeInTransaction(() -> {
            Optional<Usuario> usuarioOpt = usuarioRepositoryPort.findById(id);
            if (usuarioOpt.isEmpty()) {
                return false;
            }
            Usuario usuario = usuarioOpt.get();
            if (!skipCurrentPasswordCheck && !Boolean.FALSE.equals(usuario.getPasswordSet())) {
                if (currentPassword == null || currentPassword.trim().isEmpty()) {
                    throw new BadRequestException("Debes ingresar tu contrase\u00f1a actual para confirmar el cambio");
                }
                if (!passwordHasher.matches(currentPassword, usuario.getPasswordHash())) {
                    throw new BadRequestException("La contrase\u00f1a actual ingresada es incorrecta");
                }
                if (passwordHasher.matches(nuevaPassword, usuario.getPasswordHash())) {
                    throw new BadRequestException("La nueva contrase\u00f1a debe ser diferente a la actual");
                }
            }
            usuario.changePasswordHash(passwordHasher.encode(nuevaPassword), true);
            usuarioRepositoryPort.save(usuario);
            return true;
        });
        evictUserCache(id);
        return result;
    }

    private boolean softDeleteUser(Long id) {
        boolean result = transactionPort.executeInTransaction(() -> {
            Optional<Usuario> usuarioOpt = usuarioRepositoryPort.findById(id);
            if (usuarioOpt.isPresent()) {
                Usuario usuario = usuarioOpt.get();
                usuario.softDelete();
                usuarioRepositoryPort.save(usuario);
                return true;
            }
            return false;
        });
        evictUserCache(id);
        return result;
    }

    private void applyDniUpdate(Usuario usuario, String rawDni) {
        if (rawDni == null) {
            return;
        }
        String cleanDni = rawDni.trim();
        if (cleanDni.isEmpty()) {
            usuario.setDni(null);
            usuario.setAgeVerified(false);
        } else {
            if (!cleanDni.matches("^\\d{8}$")) {
                throw new IllegalArgumentException("El DNI debe contener exactamente 8 d\u00edgitos num\u00e9ricos.");
            }
            usuario.setDni(cleanDni);
            usuario.setAgeVerified(true);
        }
    }

    private void applyRucUpdate(Usuario usuario, Usuario src) {
        if (src.getRuc() == null) {
            return;
        }
        String cleanRuc = src.getRuc().trim();
        if (cleanRuc.isEmpty()) {
            usuario.setRuc(null);
            usuario.setRucRazonSocial(null);
            usuario.setRucDireccion(null);
            usuario.setRucVerified(false);
        } else {
            if (!cleanRuc.matches("^(10|15|16|17|20)\\d{9}$")) {
                throw new IllegalArgumentException("El RUC debe contener exactamente 11 d\u00edgitos num\u00e9ricos v\u00e1lidos.");
            }
            usuario.setRuc(cleanRuc);
            if (src.getRucRazonSocial() != null) {
                usuario.setRucRazonSocial(src.getRucRazonSocial().trim());
            }
            if (src.getRucDireccion() != null) {
                usuario.setRucDireccion(src.getRucDireccion().trim());
            }
            usuario.setRucVerified(true);
            usuario.setAgeVerified(true);
        }
    }

    private void evictUserCache(Long id) {
        if (cachePort != null && id != null) {
            cachePort.evict("users", id);
        }
    }
}
