package com.ecopizza.inventory.infrastructure.out.persistence.adapter;

import com.ecopizza.inventory.domain.model.StockMovement;
import com.ecopizza.inventory.domain.port.out.StockMovementRepositoryPort;
import com.ecopizza.inventory.infrastructure.out.persistence.mapper.StockMovementPersistenceMapper;
import com.ecopizza.inventory.infrastructure.out.persistence.repository.StockMovementJpaRepository;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Component
public class StockMovementPersistenceAdapter implements StockMovementRepositoryPort {

    private final StockMovementJpaRepository stockMovementJpaRepository;

    public StockMovementPersistenceAdapter(StockMovementJpaRepository stockMovementJpaRepository) {
        this.stockMovementJpaRepository = stockMovementJpaRepository;
    }

    @Override
    public StockMovement save(StockMovement movement) {
        return StockMovementPersistenceMapper.toDomain(
                stockMovementJpaRepository.save(StockMovementPersistenceMapper.toEntity(movement)));
    }

    @Override
    public Optional<StockMovement> findById(Integer id) {
        return stockMovementJpaRepository.findById(id).map(StockMovementPersistenceMapper::toDomain);
    }

    @Override
    public List<StockMovement> findTop200ByOrderByCreatedAtDesc() {
        return stockMovementJpaRepository.findTop200ByOrderByCreatedAtDesc().stream()
                .map(StockMovementPersistenceMapper::toDomain).toList();
    }

    @Override
    public List<StockMovement> findByIngredientId(Integer ingredientId) {
        return stockMovementJpaRepository.findByIngredientId(ingredientId).stream()
                .map(StockMovementPersistenceMapper::toDomain).toList();
    }

    @Override
    public List<StockMovement> findByItemTypeOrderByCreatedAtDesc(StockMovement.ItemType itemType) {
        return stockMovementJpaRepository.findByItemTypeOrderByCreatedAtDesc(itemType).stream()
                .map(StockMovementPersistenceMapper::toDomain).toList();
    }

    @Override
    public List<StockMovement> findByMovementTypeOrderByCreatedAtDesc(StockMovement.MovementType movementType) {
        return stockMovementJpaRepository.findByMovementTypeOrderByCreatedAtDesc(movementType).stream()
                .map(StockMovementPersistenceMapper::toDomain).toList();
    }

    @Override
    public List<StockMovement> findByCreatedAtBetweenOrderByCreatedAtDesc(LocalDateTime start, LocalDateTime end) {
        return stockMovementJpaRepository.findByCreatedAtBetweenOrderByCreatedAtDesc(start, end).stream()
                .map(StockMovementPersistenceMapper::toDomain).toList();
    }
}
