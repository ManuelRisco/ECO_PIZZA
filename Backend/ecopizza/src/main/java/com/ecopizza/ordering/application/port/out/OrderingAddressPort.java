package com.ecopizza.ordering.application.port.out;

import com.ecopizza.ordering.application.dto.CheckoutRequestDTO;

public interface OrderingAddressPort {

    Integer resolveOrCreateDeliveryAddress(Integer userId, Integer requestedAddressId, CheckoutRequestDTO.AddressDTO addressDto);
}
