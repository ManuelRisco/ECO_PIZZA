package com.ecopizza.catalog.infrastructure.out.persistence.adapter;

import com.ecopizza.catalog.domain.model.Size;
import com.ecopizza.catalog.domain.port.out.SizeRepositoryPort;
import com.ecopizza.catalog.infrastructure.out.persistence.mapper.SizePersistenceMapper;
import com.ecopizza.catalog.infrastructure.out.persistence.repository.SizeJpaRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class SizePersistenceAdapter implements SizeRepositoryPort {

    private final SizeJpaRepository sizeJpaRepository;

    public SizePersistenceAdapter(SizeJpaRepository sizeJpaRepository) {
        this.sizeJpaRepository = sizeJpaRepository;
    }

    @Override
    public List<Size> findAll() {
        return sizeJpaRepository.findAll().stream()
                .map(SizePersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public List<Size> findByDeletedAtIsNull() {
        return sizeJpaRepository.findByDeletedAtIsNull().stream()
                .map(SizePersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public Optional<Size> findById(Integer id) {
        return sizeJpaRepository.findById(id).map(SizePersistenceMapper::toDomain);
    }

    @Override
    public Optional<Size> findByIdWithLock(Integer id) {
        return sizeJpaRepository.findByIdWithLock(id).map(SizePersistenceMapper::toDomain);
    }

    @Override
    public Optional<Size> findByName(String name) {
        return sizeJpaRepository.findByName(name).map(SizePersistenceMapper::toDomain);
    }

    @Override
    public boolean existsByNameAndDeletedAtIsNull(String name) {
        return sizeJpaRepository.existsByNameAndDeletedAtIsNull(name);
    }

    @Override
    public Size save(Size size) {
        return SizePersistenceMapper.toDomain(
                sizeJpaRepository.save(SizePersistenceMapper.toEntity(size)));
    }
}
