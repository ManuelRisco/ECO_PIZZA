package com.ecopizza.catalog.domain.model;

import java.time.LocalDateTime;

public class Favorite {

    private FavoriteId id;
    private LocalDateTime createdAt;

    public Favorite() {
    }

    public Favorite(FavoriteId id, LocalDateTime createdAt) {
        this.id = id;
        this.createdAt = createdAt;
    }

    public static Favorite of(Integer userId, Integer pizzaId) {
        return new Favorite(new FavoriteId(userId, pizzaId), LocalDateTime.now());
    }

    public FavoriteId getId() {
        return id;
    }

    public void setId(FavoriteId id) {
        this.id = id;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
