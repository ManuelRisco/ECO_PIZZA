package com.ecopizza.catalog.domain.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public class Promotion {

    private static final String KEYWORD_FIRST_PURCHASE = "primera compra";
    private static final String KEYWORD_FIRST_ORDER = "primer pedido";

    private Integer id;
    private String code;
    private String name;
    private String description;
    private DiscountType discountType;
    private BigDecimal discountValue;
    private BigDecimal finalPrice;
    private BigDecimal minPurchase;
    private BigDecimal maxDiscount;
    private Boolean isActive = true;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private Integer usageLimit;
    private Integer usageCount = 0;
    private ApplicableTo applicableTo = ApplicableTo.ALL;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;

    public enum DiscountType {
        PERCENTAGE,
        FIXED_AMOUNT,
        BUNDLE
    }

    public enum ApplicableTo {
        ALL,
        PIZZAS,
        EXTRAS,
        SPECIFIC
    }

    public Promotion() {
    }

    public Promotion(Integer id, String code, String name, String description, DiscountType discountType,
                     BigDecimal discountValue, BigDecimal finalPrice, BigDecimal minPurchase, BigDecimal maxDiscount,
                     Boolean isActive, LocalDateTime startDate, LocalDateTime endDate, Integer usageLimit,
                     Integer usageCount, ApplicableTo applicableTo, LocalDateTime createdAt, LocalDateTime updatedAt,
                     LocalDateTime deletedAt) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.description = description;
        this.discountType = discountType;
        this.discountValue = discountValue;
        this.finalPrice = finalPrice;
        this.minPurchase = minPurchase;
        this.maxDiscount = maxDiscount;
        this.isActive = isActive != null ? isActive : true;
        this.startDate = startDate;
        this.endDate = endDate;
        this.usageLimit = usageLimit;
        this.usageCount = usageCount != null ? usageCount : 0;
        this.applicableTo = applicableTo != null ? applicableTo : ApplicableTo.ALL;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.deletedAt = deletedAt;
    }

    public boolean isCurrentlyActive() {
        LocalDateTime now = LocalDateTime.now();
        int currentUses = usageCount != null ? usageCount : 0;
        return Boolean.TRUE.equals(isActive)
                && startDate != null
                && endDate != null
                && !now.isBefore(startDate)
                && !now.isAfter(endDate)
                && deletedAt == null
                && (usageLimit == null || currentUses < usageLimit);
    }

    public boolean canBeUsed() {
        return isCurrentlyActive();
    }

    public void incrementUsageCount() {
        this.usageCount = (this.usageCount != null ? this.usageCount : 0) + 1;
    }

    public boolean isFirstPurchasePromotion() {
        if (this.name == null) {
            return false;
        }
        String promoName = this.name.toLowerCase();
        return promoName.contains(KEYWORD_FIRST_PURCHASE) || promoName.contains(KEYWORD_FIRST_ORDER);
    }

    public void validateDateRange() {
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("La fecha de inicio debe ser anterior a la fecha de fin");
        }
    }

    public void activate() {
        this.isActive = true;
    }

    public void deactivate() {
        this.isActive = false;
    }

    public void softDelete() {
        this.deletedAt = LocalDateTime.now();
    }

    public void restore() {
        this.deletedAt = null;
        this.isActive = true;
    }

    public void copyConfigurationFrom(Promotion source) {
        this.code = source.getCode();
        this.name = source.getName();
        this.description = source.getDescription();
        this.discountType = source.getDiscountType();
        this.discountValue = source.getDiscountValue();
        this.finalPrice = source.getFinalPrice();
        this.minPurchase = source.getMinPurchase();
        this.maxDiscount = source.getMaxDiscount();
        this.isActive = source.getIsActive();
        this.startDate = source.getStartDate();
        this.endDate = source.getEndDate();
        this.usageLimit = source.getUsageLimit();
        this.applicableTo = source.getApplicableTo();
    }

    public BigDecimal calculateDiscount(BigDecimal orderTotal) {
        if (!canBeUsed() || orderTotal == null) {
            return BigDecimal.ZERO;
        }
        if (minPurchase != null && orderTotal.compareTo(minPurchase) < 0) {
            return BigDecimal.ZERO;
        }
        return computeRawDiscountForAmount(orderTotal);
    }

    public BigDecimal calculateDiscountForItems(List<Map<String, Object>> items, BigDecimal orderTotal) {
        if (!canBeUsed() || orderTotal == null || items == null) {
            return BigDecimal.ZERO;
        }
        if (minPurchase != null && orderTotal.compareTo(minPurchase) < 0) {
            return BigDecimal.ZERO;
        }

        BigDecimal applicableTotal = BigDecimal.ZERO;
        ApplicableTo target = this.applicableTo != null ? this.applicableTo : ApplicableTo.ALL;

        for (Map<String, Object> item : items) {
            String itemType = (String) item.get("type");
            Object unitPriceObj = item.get("unitPrice");
            Object quantityObj = item.get("quantity");

            BigDecimal unitPrice = unitPriceObj instanceof Number
                    ? new BigDecimal(unitPriceObj.toString())
                    : BigDecimal.ZERO;
            int quantity = quantityObj instanceof Number
                    ? ((Number) quantityObj).intValue()
                    : 0;

            boolean isApplicable = switch (target) {
                case ALL -> true;
                case PIZZAS -> "pizza".equalsIgnoreCase(itemType);
                case EXTRAS -> "extra".equalsIgnoreCase(itemType);
                case SPECIFIC -> false;
            };

            if (isApplicable) {
                applicableTotal = applicableTotal.add(unitPrice.multiply(new BigDecimal(quantity)));
            }
        }

        if (applicableTotal.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }

        return computeRawDiscountForAmount(applicableTotal);
    }

    private BigDecimal computeRawDiscountForAmount(BigDecimal targetAmount) {
        if (discountType == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal discount = BigDecimal.ZERO;
        switch (discountType) {
            case PERCENTAGE:
                discount = targetAmount.multiply(discountValue).divide(new BigDecimal("100"));
                if (maxDiscount != null && discount.compareTo(maxDiscount) > 0) {
                    discount = maxDiscount;
                }
                break;
            case FIXED_AMOUNT:
                discount = discountValue;
                if (discount.compareTo(targetAmount) > 0) {
                    discount = targetAmount;
                }
                break;
            case BUNDLE:
                if (finalPrice != null) {
                    discount = targetAmount.subtract(finalPrice);
                    if (discount.compareTo(BigDecimal.ZERO) < 0) {
                        discount = BigDecimal.ZERO;
                    }
                }
                break;
        }
        return discount;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public DiscountType getDiscountType() {
        return discountType;
    }

    public void setDiscountType(DiscountType discountType) {
        this.discountType = discountType;
    }

    public BigDecimal getDiscountValue() {
        return discountValue;
    }

    public void setDiscountValue(BigDecimal discountValue) {
        this.discountValue = discountValue;
    }

    public BigDecimal getFinalPrice() {
        return finalPrice;
    }

    public void setFinalPrice(BigDecimal finalPrice) {
        this.finalPrice = finalPrice;
    }

    public BigDecimal getMinPurchase() {
        return minPurchase;
    }

    public void setMinPurchase(BigDecimal minPurchase) {
        this.minPurchase = minPurchase;
    }

    public BigDecimal getMaxDiscount() {
        return maxDiscount;
    }

    public void setMaxDiscount(BigDecimal maxDiscount) {
        this.maxDiscount = maxDiscount;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }

    public LocalDateTime getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDateTime startDate) {
        this.startDate = startDate;
    }

    public LocalDateTime getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDateTime endDate) {
        this.endDate = endDate;
    }

    public Integer getUsageLimit() {
        return usageLimit;
    }

    public void setUsageLimit(Integer usageLimit) {
        this.usageLimit = usageLimit;
    }

    public Integer getUsageCount() {
        return usageCount;
    }

    public void setUsageCount(Integer usageCount) {
        this.usageCount = usageCount;
    }

    public ApplicableTo getApplicableTo() {
        return applicableTo;
    }

    public void setApplicableTo(ApplicableTo applicableTo) {
        this.applicableTo = applicableTo;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public LocalDateTime getDeletedAt() {
        return deletedAt;
    }

    public void setDeletedAt(LocalDateTime deletedAt) {
        this.deletedAt = deletedAt;
    }
}
