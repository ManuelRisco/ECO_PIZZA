package com.ecopizza.ordering.infrastructure.out.acl;

import com.ecopizza.identity.application.port.in.AddressManagementUseCase;
import com.ecopizza.identity.domain.model.Address;
import com.ecopizza.ordering.application.dto.CheckoutRequestDTO;
import com.ecopizza.ordering.application.port.out.OrderingAddressPort;
import org.springframework.stereotype.Component;

@Component
public class OrderingAddressAclAdapter implements OrderingAddressPort {

    private final AddressManagementUseCase addressService;

    public OrderingAddressAclAdapter(AddressManagementUseCase addressService) {
        this.addressService = addressService;
    }

    @Override
    public Integer resolveOrCreateDeliveryAddress(Integer userId,
                                                  Integer requestedAddressId,
                                                  CheckoutRequestDTO.AddressDTO addressDto) {
        if (requestedAddressId != null) {
            var existingOpt = addressService.obtenerPorId(requestedAddressId);
            if (existingOpt.isPresent()) {
                Address existing = existingOpt.get();
                if (userId == null || userId.equals(existing.getUserId())) {
                    if (addressDto != null && addressDto.getReference() != null
                            && !addressDto.getReference().isBlank()
                            && !addressDto.getReference().trim().equals(existing.getReference())) {
                        existing.setReference(addressDto.getReference().trim());
                        addressService.actualizarAddress(existing.getId(), existing);
                    }
                    return existing.getId();
                }
            }
        }

        if (addressDto != null) {
            Address address = new Address();
            address.setUserId(userId);
            address.setLine1(addressDto.getLine1());
            address.setCity(addressDto.getCity());
            address.setDistrict(addressDto.getDistrict());
            address.setReference(addressDto.getReference());
            address.setIsDefault(addressDto.getIsDefault() != null ? addressDto.getIsDefault() : false);
            Address saved = addressService.crearAddress(address);
            return saved.getId();
        }
        return requestedAddressId;
    }
}
