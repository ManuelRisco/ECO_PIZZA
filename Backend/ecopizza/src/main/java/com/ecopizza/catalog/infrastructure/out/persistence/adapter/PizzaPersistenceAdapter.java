package com.ecopizza.catalog.infrastructure.out.persistence.adapter;

import com.ecopizza.catalog.domain.model.Pizza;
import com.ecopizza.catalog.domain.port.out.PizzaRepositoryPort;
import com.ecopizza.catalog.infrastructure.out.persistence.entity.PizzaJpaEntity;
import com.ecopizza.catalog.infrastructure.out.persistence.mapper.PizzaPersistenceMapper;
import com.ecopizza.catalog.infrastructure.out.persistence.repository.CategoryJpaRepository;
import com.ecopizza.catalog.infrastructure.out.persistence.repository.PizzaJpaRepository;
import com.ecopizza.shared.domain.valueobject.PageQuery;
import com.ecopizza.shared.domain.valueobject.PageResult;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class PizzaPersistenceAdapter implements PizzaRepositoryPort {

    private final PizzaJpaRepository pizzaJpaRepository;
    private final CategoryJpaRepository categoryJpaRepository;

    public PizzaPersistenceAdapter(PizzaJpaRepository pizzaJpaRepository,
                                   CategoryJpaRepository categoryJpaRepository) {
        this.pizzaJpaRepository = pizzaJpaRepository;
        this.categoryJpaRepository = categoryJpaRepository;
    }

    @Override
    public List<Pizza> findAll() {
        return pizzaJpaRepository.findAll().stream()
                .map(PizzaPersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public List<Pizza> findByDeletedAtIsNull() {
        return pizzaJpaRepository.findByDeletedAtIsNull().stream()
                .map(PizzaPersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public PageResult<Pizza> findAll(PageQuery query) {
        Page<PizzaJpaEntity> page = pizzaJpaRepository.findAll(PageRequest.of(query.page(), query.size()));
        return toPageResult(page);
    }

    @Override
    public PageResult<Pizza> findByDeletedAtIsNull(PageQuery query) {
        Page<PizzaJpaEntity> page = pizzaJpaRepository.findByDeletedAtIsNull(PageRequest.of(query.page(), query.size()));
        return toPageResult(page);
    }

    @Override
    public Optional<Pizza> findById(Integer id) {
        return pizzaJpaRepository.findById(id).map(PizzaPersistenceMapper::toDomain);
    }

    @Override
    public boolean existsByName(String name) {
        return pizzaJpaRepository.existsByName(name);
    }

    @Override
    public boolean existsByCategoryIdAndDeletedAtIsNull(Integer categoryId) {
        return pizzaJpaRepository.existsByCategoryIdAndDeletedAtIsNull(categoryId);
    }

    @Override
    public Pizza save(Pizza pizza) {
        PizzaJpaEntity entity = PizzaPersistenceMapper.toEntity(pizza);
        if (pizza.getCategory() != null && pizza.getCategory().getId() != null) {
            entity.setCategory(categoryJpaRepository.getReferenceById(pizza.getCategory().getId()));
        }
        Pizza saved = PizzaPersistenceMapper.toDomain(pizzaJpaRepository.save(entity));
        if (pizza.getCategory() != null && saved.getCategory() != null && saved.getCategory().getName() == null) {
            saved.setCategory(pizza.getCategory());
        }
        return saved;
    }

    private PageResult<Pizza> toPageResult(Page<PizzaJpaEntity> page) {
        return PageResult.of(
                page.getContent().stream().map(PizzaPersistenceMapper::toDomain).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements()
        );
    }
}
