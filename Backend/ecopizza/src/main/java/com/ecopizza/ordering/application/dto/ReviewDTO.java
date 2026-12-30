package com.ecopizza.ordering.application.dto;

import com.ecopizza.ordering.domain.model.Review;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class ReviewDTO {
    private Integer id;

    private Integer userId;

    @NotNull(message = "El ID del pedido es obligatorio")
    private Integer orderId;

    @NotNull(message = "La calificación es obligatoria")
    @Min(value = 1, message = "La calificación mínima es 1")
    @Max(value = 5, message = "La calificación máxima es 5")
    private Integer rating;

    private String comment;
    private Boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public ReviewDTO(Review review) {
        this.id = review.getId();
        this.userId = review.getUserId();
        this.orderId = review.getOrderId();
        this.rating = review.getRating();
        this.comment = review.getComment();
        this.active = review.getActive();
        this.createdAt = review.getCreatedAt();
        this.updatedAt = review.getUpdatedAt();
    }
}
