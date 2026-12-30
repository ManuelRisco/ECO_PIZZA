package com.ecopizza.identity.infrastructure.out.persistence.adapter;

import com.ecopizza.identity.domain.model.Address;
import com.ecopizza.identity.domain.port.out.AddressRepositoryPort;
import com.ecopizza.identity.infrastructure.out.persistence.mapper.AddressPersistenceMapper;
import com.ecopizza.identity.infrastructure.out.persistence.repository.AddressJpaRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class AddressPersistenceAdapter implements AddressRepositoryPort {

    private final AddressJpaRepository jpaRepository;
    private final AddressPersistenceMapper mapper;

    public AddressPersistenceAdapter(AddressJpaRepository jpaRepository, AddressPersistenceMapper mapper) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    public List<Address> findAll() {
        return jpaRepository.findAll().stream().map(mapper::toDomain).toList();
    }

    @Override
    public Optional<Address> findById(Integer id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<Address> findByUserId(Integer userId) {
        return jpaRepository.findByUserId(userId).stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<Address> findByUserIdAndDeletedAtIsNull(Integer userId) {
        return jpaRepository.findByUserIdAndDeletedAtIsNull(userId).stream().map(mapper::toDomain).toList();
    }

    @Override
    public Optional<Address> findByIdAndDeletedAtIsNull(Integer id) {
        return jpaRepository.findByIdAndDeletedAtIsNull(id).map(mapper::toDomain);
    }

    @Override
    public boolean existsById(Integer id) {
        return jpaRepository.existsById(id);
    }

    @Override
    public Address save(Address address) {
        return mapper.toDomain(jpaRepository.save(mapper.toEntity(address)));
    }
}
