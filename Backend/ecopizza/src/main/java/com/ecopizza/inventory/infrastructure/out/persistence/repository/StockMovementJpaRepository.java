package com.ecopizza.inventory.infrastructure.out.persistence.repository;

import com.ecopizza.inventory.domain.model.StockMovement;
import com.ecopizza.inventory.infrastructure.out.persistence.entity.StockMovementJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface StockMovementJpaRepository extends JpaRepository<StockMovementJpaEntity, Integer> {
    List<StockMovementJpaEntity> findTop200ByOrderByCreatedAtDesc();

    List<StockMovementJpaEntity> findByIngredientId(Integer ingredientId);

    List<StockMovementJpaEntity> findByItemTypeOrderByCreatedAtDesc(StockMovement.ItemType itemType);

    List<StockMovementJpaEntity> findByMovementTypeOrderByCreatedAtDesc(StockMovement.MovementType movementType);

    List<StockMovementJpaEntity> findByCreatedAtBetweenOrderByCreatedAtDesc(LocalDateTime start, LocalDateTime end);
}
