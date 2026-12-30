package com.ecopizza.payments.infrastructure.out.acl;

import com.ecopizza.identity.domain.port.out.UsuarioRepositoryPort;
import com.ecopizza.payments.application.port.out.PaymentCustomerPort;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class PaymentCustomerAclAdapter implements PaymentCustomerPort {

    private final UsuarioRepositoryPort usuarioRepositoryPort;

    public PaymentCustomerAclAdapter(UsuarioRepositoryPort usuarioRepositoryPort) {
        this.usuarioRepositoryPort = usuarioRepositoryPort;
    }

    @Override
    public Optional<PayerProfile> findPayerByUserId(Long userId) {
        if (userId == null) {
            return Optional.empty();
        }
        return usuarioRepositoryPort.findById(userId)
                .map(u -> new PayerProfile(u.getId(), u.getEmail(), u.getDni(), u.getPhone()));
    }
}
