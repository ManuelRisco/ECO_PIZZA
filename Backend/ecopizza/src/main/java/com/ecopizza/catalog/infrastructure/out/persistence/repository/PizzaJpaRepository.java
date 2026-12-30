package com.ecopizza.catalog.infrastructure.out.persistence.repository;

import com.ecopizza.catalog.infrastructure.out.persistence.entity.PizzaJpaEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PizzaJpaRepository extends JpaRepository<PizzaJpaEntity, Integer> {

    @EntityGraph(attributePaths = {"category"})
    List<PizzaJpaEntity> findAll();

    @EntityGraph(attributePaths = {"category"})
    List<PizzaJpaEntity> findByDeletedAtIsNull();

    @EntityGraph(attributePaths = {"category"})
    Page<PizzaJpaEntity> findByDeletedAtIsNull(Pageable pageable);

    @EntityGraph(attributePaths = {"category"})
    Page<PizzaJpaEntity> findAll(Pageable pageable);

    @EntityGraph(attributePaths = {"category"})
    Optional<PizzaJpaEntity> findById(Integer id);

    boolean existsByName(String name);

    boolean existsByCategoryId(Integer categoryId);

    boolean existsByCategoryIdAndDeletedAtIsNull(Integer categoryId);
}
