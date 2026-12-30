package com.ecopizza.finance.application.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class ProductionEstimateRequestDTO {
    private List<BatchItemRequest> items;

    @Getter
    @Setter
    @NoArgsConstructor
    public static class BatchItemRequest {
        private String itemType; // "PIZZA" o "EXTRA"
        private Integer pizzaId;
        private Integer sizeId;
        private Integer extraId;
        private List<Integer> extraIngredientIds;
        private Integer quantity;
    }
}
