package com.ecopizza.catalog.infrastructure.out.persistence.adapter;

import com.ecopizza.catalog.domain.model.PizzaIngredient;
import com.ecopizza.catalog.domain.model.PizzaIngredientId;
import com.ecopizza.catalog.domain.port.out.PizzaIngredientRepositoryPort;
import com.ecopizza.catalog.infrastructure.out.persistence.entity.PizzaIngredientJpaEntity;
import com.ecopizza.catalog.infrastructure.out.persistence.mapper.PizzaIngredientPersistenceMapper;
import com.ecopizza.catalog.infrastructure.out.persistence.repository.IngredientJpaRepository;
import com.ecopizza.catalog.infrastructure.out.persistence.repository.PizzaIngredientJpaRepository;
import com.ecopizza.catalog.infrastructure.out.persistence.repository.PizzaJpaRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class PizzaIngredientPersistenceAdapter implements PizzaIngredientRepositoryPort {

    private final PizzaIngredientJpaRepository pizzaIngredientJpaRepository;
    private final PizzaJpaRepository pizzaJpaRepository;
    private final IngredientJpaRepository ingredientJpaRepository;

    public PizzaIngredientPersistenceAdapter(PizzaIngredientJpaRepository pizzaIngredientJpaRepository,
                                             PizzaJpaRepository pizzaJpaRepository,
                                             IngredientJpaRepository ingredientJpaRepository) {
        this.pizzaIngredientJpaRepository = pizzaIngredientJpaRepository;
        this.pizzaJpaRepository = pizzaJpaRepository;
        this.ingredientJpaRepository = ingredientJpaRepository;
    }

    @Override
    public List<PizzaIngredient> findAll() {
        return pizzaIngredientJpaRepository.findAll().stream()
                .map(PizzaIngredientPersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public Optional<PizzaIngredient> findById(PizzaIngredientId id) {
        return pizzaIngredientJpaRepository.findById(PizzaIngredientPersistenceMapper.toEmbeddableId(id))
                .map(PizzaIngredientPersistenceMapper::toDomain);
    }

    @Override
    public List<PizzaIngredient> findByPizzaId(Integer pizzaId) {
        return pizzaIngredientJpaRepository.findByPizzaId(pizzaId).stream()
                .map(PizzaIngredientPersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public List<PizzaIngredient> findByIngredientId(Integer ingredientId) {
        return pizzaIngredientJpaRepository.findByIngredientId(ingredientId).stream()
                .map(PizzaIngredientPersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public boolean existsById(PizzaIngredientId id) {
        return pizzaIngredientJpaRepository.existsById(PizzaIngredientPersistenceMapper.toEmbeddableId(id));
    }

    @Override
    public PizzaIngredient save(PizzaIngredient pizzaIngredient) {
        Integer pizzaId = pizzaIngredient.getId() != null ? pizzaIngredient.getId().getPizzaId()
                : (pizzaIngredient.getPizza() != null ? pizzaIngredient.getPizza().getId() : null);
        Integer ingredientId = pizzaIngredient.getId() != null ? pizzaIngredient.getId().getIngredientId()
                : (pizzaIngredient.getIngredient() != null ? pizzaIngredient.getIngredient().getId() : null);

        PizzaIngredientJpaEntity entity = PizzaIngredientPersistenceMapper.toEntity(pizzaIngredient);
        if (pizzaId != null) {
            entity.setPizza(pizzaJpaRepository.getReferenceById(pizzaId));
        }
        if (ingredientId != null) {
            entity.setIngredient(ingredientJpaRepository.getReferenceById(ingredientId));
        }

        PizzaIngredient saved = PizzaIngredientPersistenceMapper.toDomain(
                pizzaIngredientJpaRepository.save(entity));
        if (pizzaIngredient.getIngredient() != null
                && (saved.getIngredient() == null || saved.getIngredient().getName() == null)) {
            saved.setIngredient(pizzaIngredient.getIngredient());
        }
        return saved;
    }

    @Override
    public void deleteById(PizzaIngredientId id) {
        pizzaIngredientJpaRepository.deleteById(PizzaIngredientPersistenceMapper.toEmbeddableId(id));
    }

    @Override
    public void deleteAllByPizzaIdAndFlush(Integer pizzaId) {
        pizzaIngredientJpaRepository.deleteAllByPizzaId(pizzaId);
        pizzaIngredientJpaRepository.flush();
    }
}
