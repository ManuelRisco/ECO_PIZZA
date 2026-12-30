package com.ecopizza.catalog.domain.model;

import java.io.Serializable;
import java.util.Objects;

public class FavoriteId implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer userId;
    private Integer pizzaId;

    public FavoriteId() {
    }

    public FavoriteId(Integer userId, Integer pizzaId) {
        this.userId = userId;
        this.pizzaId = pizzaId;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public Integer getPizzaId() {
        return pizzaId;
    }

    public void setPizzaId(Integer pizzaId) {
        this.pizzaId = pizzaId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof FavoriteId that)) return false;
        return Objects.equals(userId, that.userId) && Objects.equals(pizzaId, that.pizzaId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId, pizzaId);
    }
}
