package com.ecopizza.catalog.domain.port.out;

import com.ecopizza.catalog.domain.model.Category;

import java.util.List;
import java.util.Optional;

public interface CategoryRepositoryPort {

    List<Category> findAll();

    List<Category> findByDeletedAtIsNull();

    Optional<Category> findById(Integer id);

    Optional<Category> findByName(String name);

    boolean existsById(Integer id);

    boolean existsByNameAndDeletedAtIsNull(String name);

    Category save(Category category);
}
