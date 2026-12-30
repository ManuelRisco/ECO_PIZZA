package com.ecopizza.identity.domain.port.out;

import com.ecopizza.identity.domain.model.Address;

import java.util.List;
import java.util.Optional;

public interface AddressRepositoryPort {

    List<Address> findAll();

    Optional<Address> findById(Integer id);

    List<Address> findByUserId(Integer userId);

    List<Address> findByUserIdAndDeletedAtIsNull(Integer userId);

    Optional<Address> findByIdAndDeletedAtIsNull(Integer id);

    boolean existsById(Integer id);

    Address save(Address address);
}
