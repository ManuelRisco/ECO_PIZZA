package com.ecopizza.identity.application.port.in;

import com.ecopizza.identity.domain.model.Address;

import java.util.List;
import java.util.Optional;

public interface AddressManagementUseCase {

    List<Address> listarAddresses();

    Optional<Address> obtenerPorId(Integer id);

    List<Address> obtenerPorUserId(Integer userId);

    Address crearAddress(Address address);

    Address actualizarAddress(Integer id, Address address);

    void eliminarAddress(Integer id);
}
