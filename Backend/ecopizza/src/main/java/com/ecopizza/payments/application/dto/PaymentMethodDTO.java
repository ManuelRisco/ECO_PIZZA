package com.ecopizza.payments.application.dto;

import com.ecopizza.payments.domain.model.PaymentMethod;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class PaymentMethodDTO {
    private Integer id;
    private String name;
    private String description;

    @JsonProperty("isActive")
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    private boolean isActive;

    private int displayOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;

    @Getter(AccessLevel.NONE)
    private boolean inUse;

    public PaymentMethodDTO(PaymentMethod paymentMethod) {
        this.id = paymentMethod.getId();
        this.name = paymentMethod.getName();
        this.description = paymentMethod.getDescription();
        this.isActive = paymentMethod.isActive();
        this.displayOrder = paymentMethod.getDisplayOrder();
        this.createdAt = paymentMethod.getCreatedAt();
        this.updatedAt = paymentMethod.getUpdatedAt();
        this.deletedAt = paymentMethod.getDeletedAt();
    }

    @JsonProperty("isActive")
    public boolean getIsActive() {
        return isActive;
    }

    @JsonProperty("isActive")
    public void setIsActive(boolean isActive) {
        this.isActive = isActive;
    }

    public boolean getInUse() {
        return inUse;
    }
}
