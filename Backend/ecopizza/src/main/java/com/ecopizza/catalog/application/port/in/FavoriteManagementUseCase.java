package com.ecopizza.catalog.application.port.in;

import com.ecopizza.catalog.domain.model.Favorite;
import com.ecopizza.catalog.domain.model.FavoriteId;

import java.util.List;
import java.util.Optional;

public interface FavoriteManagementUseCase {

    List<Favorite> listarFavorites();

    Optional<Favorite> obtenerPorId(FavoriteId id);

    List<Favorite> obtenerPorUserId(Integer userId);

    List<Favorite> obtenerPorPizzaId(Integer pizzaId);

    Favorite crearFavorite(Favorite favorite);

    void eliminarFavorite(FavoriteId id);
}
