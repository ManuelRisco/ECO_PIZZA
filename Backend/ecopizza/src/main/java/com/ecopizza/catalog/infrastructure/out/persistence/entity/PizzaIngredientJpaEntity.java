package com.ecopizza.catalog.infrastructure.out.persistence.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "pizza_ingredients")
@Getter
@Setter
@NoArgsConstructor
public class PizzaIngredientJpaEntity {

    @EmbeddedId
    private PizzaIngredientIdEmbeddable id = new PizzaIngredientIdEmbeddable();

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("pizzaId")
    @JoinColumn(name = "pizzaId")
    private PizzaJpaEntity pizza;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("ingredientId")
    @JoinColumn(name = "ingredientId")
    private IngredientJpaEntity ingredient;

    @Column(nullable = false)
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    private boolean isDefault = true;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal quantity = new BigDecimal("50.00");

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public boolean getIsDefault() {
        return isDefault;
    }

    public void setIsDefault(boolean isDefault) {
        this.isDefault = isDefault;
    }

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) this.createdAt = LocalDateTime.now();
        if (this.quantity == null || this.quantity.compareTo(BigDecimal.ZERO) <= 0) {
            this.quantity = new BigDecimal("50.00");
        }
    }
}
