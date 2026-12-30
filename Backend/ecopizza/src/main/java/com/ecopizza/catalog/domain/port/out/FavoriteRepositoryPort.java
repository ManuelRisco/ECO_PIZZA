package com.ecopizza.catalog.domain.port.out;

import com.ecopizza.catalog.domain.model.Favorite;
import com.ecopizza.catalog.domain.model.FavoriteId;

import java.util.List;
import java.util.Optional;

public interface FavoriteRepositoryPort {

    List<Favorite> findAll();

    Optional<Favorite> findById(FavoriteId id);

    List<Favorite> findByUserId(Integer userId);

    List<Favorite> findByPizzaId(Integer pizzaId);

    boolean existsById(FavoriteId id);

    Favorite save(Favorite favorite);

    void deleteById(FavoriteId id);
}
