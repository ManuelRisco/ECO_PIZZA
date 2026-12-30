package com.ecopizza.catalog.application.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class PizzaCreateDTO {
    private Integer categoryId;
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

    private List<PizzaIngredientDTO> recipe;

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
