package com.ecopizza.catalog.domain.port.out;

import com.ecopizza.catalog.domain.model.Size;

import java.util.List;
import java.util.Optional;

public interface SizeRepositoryPort {

    List<Size> findAll();

    List<Size> findByDeletedAtIsNull();

    Optional<Size> findById(Integer id);

    Optional<Size> findByIdWithLock(Integer id);

    Optional<Size> findByName(String name);

    boolean existsByNameAndDeletedAtIsNull(String name);

    Size save(Size size);
}
