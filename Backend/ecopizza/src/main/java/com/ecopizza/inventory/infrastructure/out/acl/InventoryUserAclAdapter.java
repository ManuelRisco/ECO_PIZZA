package com.ecopizza.inventory.infrastructure.out.acl;

import com.ecopizza.identity.domain.model.Usuario;
import com.ecopizza.identity.domain.port.out.UsuarioRepositoryPort;
import com.ecopizza.inventory.application.port.out.InventoryUserLookupPort;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
public class InventoryUserAclAdapter implements InventoryUserLookupPort {

    private final UsuarioRepositoryPort usuarioRepository;

    public InventoryUserAclAdapter(UsuarioRepositoryPort usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public Map<Integer, String> findAllUserDisplayNames() {
        return usuarioRepository.findAll().stream()
                .collect(Collectors.toMap(
                        u -> u.getId().intValue(),
                        this::displayName,
                        (a, b) -> a));
    }

    @Override
    public Optional<String> findUserDisplayName(Integer userId) {
        if (userId == null) {
            return Optional.empty();
        }
        return usuarioRepository.findById(userId.longValue()).map(this::displayName);
    }

    @Override
    public Map<Integer, CustomerContact> findAllCustomerContacts() {
        return usuarioRepository.findAll().stream()
                .collect(Collectors.toMap(
                        u -> u.getId().intValue(),
                        u -> new CustomerContact(displayName(u), u.getEmail()),
                        (a, b) -> a));
    }

    private String displayName(Usuario u) {
        return u.displayName();
    }
}
