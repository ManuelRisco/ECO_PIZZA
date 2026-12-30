package com.ecopizza.catalog.infrastructure.out.persistence.repository;

import com.ecopizza.catalog.infrastructure.out.persistence.entity.CategoryJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoryJpaRepository extends JpaRepository<CategoryJpaEntity, Integer> {
    boolean existsByName(String name);
    boolean existsByNameAndDeletedAtIsNull(String name);
    boolean existsByNameAndDeletedAtIsNullAndIdNot(String name, Integer id);
    Optional<CategoryJpaEntity> findByName(String name);
    Optional<CategoryJpaEntity> findByIdAndDeletedAtIsNull(Integer id);
    List<CategoryJpaEntity> findByDeletedAtIsNull();
}
