package com.ecopizza.catalog.application.dto;

import com.ecopizza.catalog.domain.model.Promotion;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class PromotionDTO {

    private Integer id;
    private String code;
    private String name;
    private String description;
    private String discountType;
    private BigDecimal discountValue;
    private BigDecimal finalPrice;
    private BigDecimal minPurchase;
    private BigDecimal maxDiscount;
    private Boolean isActive;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private Integer usageLimit;
    private Integer usageCount;
    private String applicableTo;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;
    private Boolean currentlyActive;
    private Integer remainingUses;

    public PromotionDTO(Promotion promotion) {
        this.id = promotion.getId();
        this.code = promotion.getCode();
        this.name = promotion.getName();
        this.description = promotion.getDescription();
        this.discountType = promotion.getDiscountType() != null ? promotion.getDiscountType().name() : null;
        this.discountValue = promotion.getDiscountValue();
        this.finalPrice = promotion.getFinalPrice();
        this.minPurchase = promotion.getMinPurchase();
        this.maxDiscount = promotion.getMaxDiscount();
        this.isActive = promotion.getIsActive();
        this.startDate = promotion.getStartDate();
        this.endDate = promotion.getEndDate();
        this.usageLimit = promotion.getUsageLimit();
        this.usageCount = promotion.getUsageCount();
        this.applicableTo = promotion.getApplicableTo() != null ? promotion.getApplicableTo().name() : null;
        this.createdAt = promotion.getCreatedAt();
        this.updatedAt = promotion.getUpdatedAt();
        this.deletedAt = promotion.getDeletedAt();

        this.currentlyActive = promotion.isCurrentlyActive();
        this.remainingUses = promotion.getUsageLimit() != null
                ? promotion.getUsageLimit() - promotion.getUsageCount()
                : null;
    }
}
