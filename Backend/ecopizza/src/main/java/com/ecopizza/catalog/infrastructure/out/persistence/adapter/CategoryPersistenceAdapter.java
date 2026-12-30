package com.ecopizza.catalog.infrastructure.out.persistence.adapter;

import com.ecopizza.catalog.domain.model.Category;
import com.ecopizza.catalog.domain.port.out.CategoryRepositoryPort;
import com.ecopizza.catalog.infrastructure.out.persistence.mapper.CategoryPersistenceMapper;
import com.ecopizza.catalog.infrastructure.out.persistence.repository.CategoryJpaRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class CategoryPersistenceAdapter implements CategoryRepositoryPort {

    private final CategoryJpaRepository categoryJpaRepository;

    public CategoryPersistenceAdapter(CategoryJpaRepository categoryJpaRepository) {
        this.categoryJpaRepository = categoryJpaRepository;
    }

    @Override
    public List<Category> findAll() {
        return categoryJpaRepository.findAll().stream()
                .map(CategoryPersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public List<Category> findByDeletedAtIsNull() {
        return categoryJpaRepository.findByDeletedAtIsNull().stream()
                .map(CategoryPersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public Optional<Category> findById(Integer id) {
        return categoryJpaRepository.findById(id).map(CategoryPersistenceMapper::toDomain);
    }

    @Override
    public Optional<Category> findByName(String name) {
        return categoryJpaRepository.findByName(name).map(CategoryPersistenceMapper::toDomain);
    }

    @Override
    public boolean existsById(Integer id) {
        return categoryJpaRepository.existsById(id);
    }

    @Override
    public boolean existsByNameAndDeletedAtIsNull(String name) {
        return categoryJpaRepository.existsByNameAndDeletedAtIsNull(name);
    }

    @Override
    public Category save(Category category) {
        return CategoryPersistenceMapper.toDomain(
                categoryJpaRepository.save(CategoryPersistenceMapper.toEntity(category)));
    }
}
