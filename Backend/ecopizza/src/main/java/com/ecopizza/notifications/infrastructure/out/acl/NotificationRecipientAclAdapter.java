package com.ecopizza.notifications.infrastructure.out.acl;

import com.ecopizza.identity.domain.model.Usuario;
import com.ecopizza.identity.domain.port.out.UsuarioRepositoryPort;
import com.ecopizza.notifications.application.port.out.NotificationRecipientPort;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

@Component
public class NotificationRecipientAclAdapter implements NotificationRecipientPort {

    private final UsuarioRepositoryPort usuarioRepositoryPort;

    public NotificationRecipientAclAdapter(UsuarioRepositoryPort usuarioRepositoryPort) {
        this.usuarioRepositoryPort = usuarioRepositoryPort;
    }

    @Override
    public List<String> findActiveAdminEmails() {
        List<Usuario> admins = usuarioRepositoryPort.findByRoleAndDeletedAtIsNull(Usuario.Role.ADMIN);
        if (admins == null) {
            return List.of();
        }
        return admins.stream()
                .map(Usuario::getEmail)
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(email -> !email.isBlank())
                .toList();
    }
}
