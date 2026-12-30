package com.ecopizza.catalog.application.dto;

import com.ecopizza.catalog.domain.model.Pizza;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class PizzaDTO {
    private Integer id;
    private Integer categoryId;
    private String categoryName;
    private String name;
    private String description;
    private String imageUrl;
    private BigDecimal price;

    @JsonProperty("isAvailable")
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    private boolean isAvailable;

    @JsonProperty("isPopular")
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    private boolean isPopular;

    private List<String> ingredients;
    private List<PizzaIngredientDTO> recipe;
    private Integer availableStock;
    private BigDecimal productionCost;
    private BigDecimal profitMargin;
    private Integer recipeCount;
    private boolean lowStock;
    private boolean outOfStock;
    private LocalDateTime deletedAt;

    public PizzaDTO(Pizza pizza) {
        this.id = pizza.getId();
        this.categoryId = pizza.getCategory() != null ? pizza.getCategory().getId() : null;
        this.categoryName = pizza.getCategory() != null ? pizza.getCategory().getName() : null;
        this.name = pizza.getName();
        this.description = pizza.getDescription();
        this.imageUrl = pizza.getImageUrl();
        this.price = pizza.getPrice();
        this.isAvailable = pizza.getIsAvailable();
        this.isPopular = pizza.getIsPopular();
        this.deletedAt = pizza.getDeletedAt();
    }

    @JsonProperty("isAvailable")
    public boolean getIsAvailable() {
        return isAvailable;
    }

    @JsonProperty("isAvailable")
    public void setIsAvailable(boolean isAvailable) {
        this.isAvailable = isAvailable;
    }

    @JsonProperty("isPopular")
    public boolean getIsPopular() {
        return isPopular;
    }

    @JsonProperty("isPopular")
    public void setIsPopular(boolean isPopular) {
        this.isPopular = isPopular;
    }
}
