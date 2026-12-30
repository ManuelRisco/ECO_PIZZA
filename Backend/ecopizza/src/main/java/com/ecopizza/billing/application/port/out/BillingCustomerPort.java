package com.ecopizza.billing.application.port.out;

import com.ecopizza.identity.domain.model.Usuario;

import java.util.Optional;

public interface BillingCustomerPort {

    Optional<Usuario> findCustomerById(Long userId);

    Usuario saveCustomer(Usuario usuario);

    boolean isNameUsedByOtherUser(String trimmedName, Long excludeUserId);

    Optional<String> findShippingAddressText(Integer addressId);
}
