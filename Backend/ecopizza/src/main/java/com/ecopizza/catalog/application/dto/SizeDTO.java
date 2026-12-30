package com.ecopizza.catalog.application.dto;

import com.ecopizza.catalog.domain.model.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class SizeDTO {
    private Integer id;
    private String name;
    private BigDecimal extraCost;
    private BigDecimal recipeMultiplier;
    private Integer stockQuantity;
    private Integer minStock;
    private String description;
    private Integer displayOrder;
    private LocalDateTime deletedAt;

    public SizeDTO(Size size) {
        this.id = size.getId();
        this.name = size.getName();
        this.extraCost = size.getExtraCost();
        this.recipeMultiplier = size.getRecipeMultiplier() != null ? size.getRecipeMultiplier() : BigDecimal.ONE;
        this.stockQuantity = size.getStockQuantity();
        this.minStock = size.getMinStock();
        this.description = size.getDescription();
        this.displayOrder = size.getDisplayOrder();
        this.deletedAt = size.getDeletedAt();
    }

    public Integer getStockQuantity() {
        return stockQuantity != null ? stockQuantity : 0;
    }

    public Integer getMinStock() {
        return minStock != null ? minStock : 0;
    }
}
