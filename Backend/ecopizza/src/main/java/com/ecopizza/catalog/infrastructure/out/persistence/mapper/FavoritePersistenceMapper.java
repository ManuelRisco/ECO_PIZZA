package com.ecopizza.catalog.infrastructure.out.persistence.mapper;

import com.ecopizza.catalog.domain.model.Favorite;
import com.ecopizza.catalog.domain.model.FavoriteId;
import com.ecopizza.catalog.infrastructure.out.persistence.entity.FavoriteIdEmbeddable;
import com.ecopizza.catalog.infrastructure.out.persistence.entity.FavoriteJpaEntity;

public final class FavoritePersistenceMapper {

    private FavoritePersistenceMapper() {
    }

    public static FavoriteIdEmbeddable toEmbeddableId(FavoriteId id) {
        if (id == null) {
            return null;
        }
        return new FavoriteIdEmbeddable(id.getUserId(), id.getPizzaId());
    }

    public static FavoriteId toDomainId(FavoriteIdEmbeddable id) {
        if (id == null) {
            return null;
        }
        return new FavoriteId(id.getUserId(), id.getPizzaId());
    }

    public static Favorite toDomain(FavoriteJpaEntity e) {
        if (e == null) {
            return null;
        }
        return new Favorite(toDomainId(e.getId()), e.getCreatedAt());
    }

    public static FavoriteJpaEntity toEntity(Favorite d) {
        if (d == null) {
            return null;
        }
        FavoriteJpaEntity e = new FavoriteJpaEntity();
        e.setId(toEmbeddableId(d.getId()));
        e.setCreatedAt(d.getCreatedAt());
        return e;
    }
}
