package com.ecopizza.catalog.application.dto;

import com.ecopizza.catalog.domain.model.Favorite;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class FavoriteDTO {

    @NotNull(message = "El ID del usuario es obligatorio")
    private Integer userId;

    @NotNull(message = "El ID de la pizza es obligatorio")
    private Integer pizzaId;

    private LocalDateTime createdAt;

    public FavoriteDTO(Favorite favorite) {
        if (favorite.getId() != null) {
            this.userId = favorite.getId().getUserId();
            this.pizzaId = favorite.getId().getPizzaId();
        }
        this.createdAt = favorite.getCreatedAt();
    }
}
