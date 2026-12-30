package com.ecopizza.catalog.application.dto;

import com.ecopizza.catalog.domain.model.Ingredient;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class IngredientDTO {
    private Integer id;
    private String name;
    private BigDecimal extraCost;

    @JsonProperty("isAvailable")
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    private boolean isAvailable;

    private String unit;
    private BigDecimal stockQuantity;
    private BigDecimal minStock;
    private BigDecimal unitCost;
    private BigDecimal extraPortionQuantity;

    @JsonProperty("allowAsExtra")
    private Boolean allowAsExtra;

    private boolean lowStock;
    private boolean outOfStock;
    private LocalDateTime deletedAt;

    public IngredientDTO(Ingredient ingredient) {
        this.id = ingredient.getId();
        this.name = ingredient.getName();
        this.extraCost = ingredient.getExtraCost();
        this.isAvailable = ingredient.isAvailable();
        this.unit = ingredient.getUnit() != null ? ingredient.getUnit() : "g";
        this.stockQuantity = ingredient.getStockQuantity() != null ? ingredient.getStockQuantity() : BigDecimal.ZERO;
        this.minStock = ingredient.getMinStock() != null ? ingredient.getMinStock() : BigDecimal.ZERO;
        this.unitCost = ingredient.getUnitCost() != null ? ingredient.getUnitCost() : BigDecimal.ZERO;
        this.extraPortionQuantity = ingredient.getExtraPortionQuantity() != null ? ingredient.getExtraPortionQuantity() : new BigDecimal("50.00");
        this.allowAsExtra = ingredient.isAllowAsExtra();
        this.outOfStock = this.stockQuantity.compareTo(BigDecimal.ZERO) <= 0;
        this.lowStock = !this.outOfStock && this.stockQuantity.compareTo(this.minStock) <= 0;
        this.deletedAt = ingredient.getDeletedAt();
    }

    @JsonProperty("isAvailable")
    public boolean getIsAvailable() {
        return isAvailable;
    }

    @JsonProperty("isAvailable")
    public void setIsAvailable(boolean isAvailable) {
        this.isAvailable = isAvailable;
    }
}
