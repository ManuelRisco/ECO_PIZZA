package com.ecopizza.inventory.domain.port.out;

import com.ecopizza.inventory.domain.model.StockMovement;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface StockMovementRepositoryPort {

    StockMovement save(StockMovement movement);

    Optional<StockMovement> findById(Integer id);

    List<StockMovement> findTop200ByOrderByCreatedAtDesc();

    List<StockMovement> findByIngredientId(Integer ingredientId);

    List<StockMovement> findByItemTypeOrderByCreatedAtDesc(StockMovement.ItemType itemType);

    List<StockMovement> findByMovementTypeOrderByCreatedAtDesc(StockMovement.MovementType movementType);

    List<StockMovement> findByCreatedAtBetweenOrderByCreatedAtDesc(LocalDateTime start, LocalDateTime end);
}
