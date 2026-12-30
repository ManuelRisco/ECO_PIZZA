package com.ecopizza.catalog.infrastructure.out.persistence.repository;

import com.ecopizza.catalog.infrastructure.out.persistence.entity.PizzaIngredientIdEmbeddable;
import com.ecopizza.catalog.infrastructure.out.persistence.entity.PizzaIngredientJpaEntity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PizzaIngredientJpaRepository extends JpaRepository<PizzaIngredientJpaEntity, PizzaIngredientIdEmbeddable> {

    @EntityGraph(attributePaths = {"ingredient"})
    List<PizzaIngredientJpaEntity> findAll();

    @EntityGraph(attributePaths = {"ingredient"})
    Optional<PizzaIngredientJpaEntity> findById(PizzaIngredientIdEmbeddable id);

    @EntityGraph(attributePaths = {"ingredient"})
    List<PizzaIngredientJpaEntity> findByPizzaId(Integer pizzaId);

    @EntityGraph(attributePaths = {"ingredient"})
    List<PizzaIngredientJpaEntity> findByIngredientId(Integer ingredientId);

    @Modifying
    @Query("DELETE FROM PizzaIngredientJpaEntity pi WHERE pi.id.pizzaId = :pizzaId")
    void deleteAllByPizzaId(@Param("pizzaId") Integer pizzaId);
}
