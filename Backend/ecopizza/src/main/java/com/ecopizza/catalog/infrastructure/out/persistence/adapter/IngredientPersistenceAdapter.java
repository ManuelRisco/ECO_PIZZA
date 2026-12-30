package com.ecopizza.catalog.infrastructure.out.persistence.adapter;

import com.ecopizza.catalog.domain.model.Ingredient;
import com.ecopizza.catalog.domain.port.out.IngredientRepositoryPort;
import com.ecopizza.catalog.infrastructure.out.persistence.mapper.IngredientPersistenceMapper;
import com.ecopizza.catalog.infrastructure.out.persistence.repository.IngredientJpaRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class IngredientPersistenceAdapter implements IngredientRepositoryPort {

    private final IngredientJpaRepository ingredientJpaRepository;

    public IngredientPersistenceAdapter(IngredientJpaRepository ingredientJpaRepository) {
        this.ingredientJpaRepository = ingredientJpaRepository;
    }

    @Override
    public List<Ingredient> findAll() {
        return ingredientJpaRepository.findAll().stream()
                .map(IngredientPersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public List<Ingredient> findByDeletedAtIsNull() {
        return ingredientJpaRepository.findByDeletedAtIsNull().stream()
                .map(IngredientPersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public Optional<Ingredient> findById(Integer id) {
        return ingredientJpaRepository.findById(id).map(IngredientPersistenceMapper::toDomain);
    }

    @Override
    public Optional<Ingredient> findByIdWithLock(Integer id) {
        return ingredientJpaRepository.findByIdWithLock(id).map(IngredientPersistenceMapper::toDomain);
    }

    @Override
    public Optional<Ingredient> findByName(String name) {
        return ingredientJpaRepository.findByName(name).map(IngredientPersistenceMapper::toDomain);
    }

    @Override
    public boolean existsByNameAndDeletedAtIsNull(String name) {
        return ingredientJpaRepository.existsByNameAndDeletedAtIsNull(name);
    }

    @Override
    public Ingredient save(Ingredient ingredient) {
        return IngredientPersistenceMapper.toDomain(
                ingredientJpaRepository.save(IngredientPersistenceMapper.toEntity(ingredient)));
    }
}
