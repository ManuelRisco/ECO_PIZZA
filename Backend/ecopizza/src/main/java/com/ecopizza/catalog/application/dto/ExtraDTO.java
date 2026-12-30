package com.ecopizza.catalog.application.dto;

import com.ecopizza.catalog.domain.model.Extra;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class ExtraDTO {

    private Integer id;
    private String name;
    private String description;
    private String imageUrl;
    private BigDecimal price;
    private String category;
    private Boolean isAvailable;
    private Integer displayOrder;
    private Integer stockQuantity;
    private Integer minStock;
    private BigDecimal unitCost;
    private BigDecimal profitMargin;
    private boolean lowStock;
    private boolean outOfStock;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;

    public ExtraDTO(Extra extra) {
        this.id = extra.getId();
        this.name = extra.getName();
        this.description = extra.getDescription();
        this.imageUrl = extra.getImageUrl();
        this.price = extra.getPrice();
        this.category = extra.getCategory() != null ? extra.getCategory().name() : null;
        this.isAvailable = extra.getIsAvailable();
        this.displayOrder = extra.getDisplayOrder() != null ? extra.getDisplayOrder() : 0;
        this.stockQuantity = extra.getStockQuantity() != null ? extra.getStockQuantity() : 0;
        this.minStock = extra.getMinStock() != null ? extra.getMinStock() : 5;
        this.unitCost = extra.getUnitCost() != null ? extra.getUnitCost() : BigDecimal.ZERO;
        if (this.price != null && this.price.compareTo(BigDecimal.ZERO) > 0) {
            this.profitMargin = this.price.subtract(this.unitCost)
                    .multiply(new BigDecimal("100"))
                    .divide(this.price, 2, RoundingMode.HALF_UP);
        } else {
            this.profitMargin = BigDecimal.ZERO;
        }
        this.outOfStock = this.stockQuantity <= 0;
        this.lowStock = !this.outOfStock && this.stockQuantity <= this.minStock;
        this.createdAt = extra.getCreatedAt();
        this.updatedAt = extra.getUpdatedAt();
        this.deletedAt = extra.getDeletedAt();
    }
}
