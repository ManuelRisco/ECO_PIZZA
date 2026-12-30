package com.ecopizza.catalog.infrastructure.out.persistence.repository;

import com.ecopizza.catalog.infrastructure.out.persistence.entity.IngredientJpaEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface IngredientJpaRepository extends JpaRepository<IngredientJpaEntity, Integer> {
    boolean existsByName(String name);
    boolean existsByNameAndDeletedAtIsNull(String name);
    boolean existsByNameAndDeletedAtIsNullAndIdNot(String name, Integer id);
    Optional<IngredientJpaEntity> findByName(String name);
    Optional<IngredientJpaEntity> findByNameAndDeletedAtIsNull(String name);
    List<IngredientJpaEntity> findByDeletedAtIsNull();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM IngredientJpaEntity i WHERE i.id = :id")
    Optional<IngredientJpaEntity> findByIdWithLock(@Param("id") Integer id);
}
