package com.ecopizza.billing.infrastructure.out.acl;

import com.ecopizza.billing.application.port.out.BillingCustomerPort;
import com.ecopizza.identity.application.port.in.AddressManagementUseCase;
import com.ecopizza.identity.domain.model.Address;
import com.ecopizza.identity.domain.model.Usuario;
import com.ecopizza.identity.domain.port.out.UsuarioRepositoryPort;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class BillingCustomerAclAdapter implements BillingCustomerPort {

    private final UsuarioRepositoryPort usuarioRepository;
    private final AddressManagementUseCase addressService;

    public BillingCustomerAclAdapter(UsuarioRepositoryPort usuarioRepository, AddressManagementUseCase addressService) {
        this.usuarioRepository = usuarioRepository;
        this.addressService = addressService;
    }

    @Override
    public Optional<Usuario> findCustomerById(Long userId) {
        return usuarioRepository.findById(userId);
    }

    @Override
    public Usuario saveCustomer(Usuario usuario) {
        return usuarioRepository.saveAndFlush(usuario);
    }

    @Override
    public boolean isNameUsedByOtherUser(String trimmedName, Long excludeUserId) {
        if (trimmedName == null || trimmedName.isBlank()) {
            return false;
        }
        return usuarioRepository.findAll().stream()
                .anyMatch(u -> u.getName() != null
                        && u.getName().equalsIgnoreCase(trimmedName)
                        && !u.getId().equals(excludeUserId));
    }

    @Override
    public Optional<String> findShippingAddressText(Integer addressId) {
        if (addressId == null) {
            return Optional.empty();
        }
        return addressService.obtenerPorId(addressId)
                .map(Address::toFormattedUpperText)
                .filter(text -> !text.isBlank());
    }
}
