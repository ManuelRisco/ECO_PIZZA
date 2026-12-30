package com.ecopizza.catalog.application.usecase.favorite;

import com.ecopizza.catalog.application.port.in.FavoriteManagementUseCase;
import com.ecopizza.catalog.domain.model.Favorite;
import com.ecopizza.catalog.domain.model.FavoriteId;
import com.ecopizza.catalog.domain.port.out.FavoriteRepositoryPort;
import com.ecopizza.shared.domain.port.out.TransactionPort;

import java.util.List;
import java.util.Optional;

public class FavoriteManagementService implements FavoriteManagementUseCase {

    private final FavoriteRepositoryPort favoriteRepository;
    private final TransactionPort transactionPort;

    public FavoriteManagementService(FavoriteRepositoryPort favoriteRepository,
                                     TransactionPort transactionPort) {
        this.favoriteRepository = favoriteRepository;
        this.transactionPort = transactionPort;
    }

    @Override
    public List<Favorite> listarFavorites() {
        return transactionPort.executeReadOnly(favoriteRepository::findAll);
    }

    @Override
    public Optional<Favorite> obtenerPorId(FavoriteId id) {
        return transactionPort.executeReadOnly(() -> favoriteRepository.findById(id));
    }

    @Override
    public List<Favorite> obtenerPorUserId(Integer userId) {
        return transactionPort.executeReadOnly(() -> favoriteRepository.findByUserId(userId));
    }

    @Override
    public List<Favorite> obtenerPorPizzaId(Integer pizzaId) {
        return transactionPort.executeReadOnly(() -> favoriteRepository.findByPizzaId(pizzaId));
    }

    @Override
    public Favorite crearFavorite(Favorite favorite) {
        return transactionPort.executeInTransaction(() -> {
            if (favoriteRepository.existsById(favorite.getId())) {
                throw new IllegalArgumentException("Este favorito ya existe");
            }
            return favoriteRepository.save(favorite);
        });
    }

    @Override
    public void eliminarFavorite(FavoriteId id) {
        transactionPort.executeInTransactionVoid(() -> {
            if (!favoriteRepository.existsById(id)) {
                throw new IllegalArgumentException("Favorite no encontrado");
            }
            favoriteRepository.deleteById(id);
        });
    }
}
