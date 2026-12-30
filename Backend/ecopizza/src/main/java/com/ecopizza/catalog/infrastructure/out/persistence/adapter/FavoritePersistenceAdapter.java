package com.ecopizza.catalog.infrastructure.out.persistence.adapter;

import com.ecopizza.catalog.domain.model.Favorite;
import com.ecopizza.catalog.domain.model.FavoriteId;
import com.ecopizza.catalog.domain.port.out.FavoriteRepositoryPort;
import com.ecopizza.catalog.infrastructure.out.persistence.mapper.FavoritePersistenceMapper;
import com.ecopizza.catalog.infrastructure.out.persistence.repository.FavoriteJpaRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class FavoritePersistenceAdapter implements FavoriteRepositoryPort {

    private final FavoriteJpaRepository favoriteJpaRepository;

    public FavoritePersistenceAdapter(FavoriteJpaRepository favoriteJpaRepository) {
        this.favoriteJpaRepository = favoriteJpaRepository;
    }

    @Override
    public List<Favorite> findAll() {
        return favoriteJpaRepository.findAll().stream()
                .map(FavoritePersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public Optional<Favorite> findById(FavoriteId id) {
        return favoriteJpaRepository.findById(FavoritePersistenceMapper.toEmbeddableId(id))
                .map(FavoritePersistenceMapper::toDomain);
    }

    @Override
    public List<Favorite> findByUserId(Integer userId) {
        return favoriteJpaRepository.findByIdUserId(userId).stream()
                .map(FavoritePersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public List<Favorite> findByPizzaId(Integer pizzaId) {
        return favoriteJpaRepository.findByIdPizzaId(pizzaId).stream()
                .map(FavoritePersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public boolean existsById(FavoriteId id) {
        return favoriteJpaRepository.existsById(FavoritePersistenceMapper.toEmbeddableId(id));
    }

    @Override
    public Favorite save(Favorite favorite) {
        return FavoritePersistenceMapper.toDomain(
                favoriteJpaRepository.save(FavoritePersistenceMapper.toEntity(favorite)));
    }

    @Override
    public void deleteById(FavoriteId id) {
        favoriteJpaRepository.deleteById(FavoritePersistenceMapper.toEmbeddableId(id));
    }
}
