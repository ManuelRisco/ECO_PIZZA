package com.ecopizza.catalog.infrastructure.out.persistence.repository;

import com.ecopizza.catalog.infrastructure.out.persistence.entity.FavoriteIdEmbeddable;
import com.ecopizza.catalog.infrastructure.out.persistence.entity.FavoriteJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FavoriteJpaRepository extends JpaRepository<FavoriteJpaEntity, FavoriteIdEmbeddable> {

    List<FavoriteJpaEntity> findByIdUserId(Integer userId);

    List<FavoriteJpaEntity> findByIdPizzaId(Integer pizzaId);
}
