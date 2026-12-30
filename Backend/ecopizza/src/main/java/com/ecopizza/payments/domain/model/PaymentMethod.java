package com.ecopizza.payments.domain.model;

import java.time.LocalDateTime;
import java.util.Locale;

public class PaymentMethod {

    private Integer id;
    private String name;
    private String description;
    private boolean active = true;
    private int displayOrder = 0;
    private LocalDateTime createdAt = LocalDateTime.now();
    private LocalDateTime updatedAt = LocalDateTime.now();
    private LocalDateTime deletedAt;

    public PaymentMethod() {
    }

    public PaymentMethod(Integer id, String name, String description, boolean active,
                         int displayOrder, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.active = active;
        this.displayOrder = displayOrder;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public PaymentMethod(Integer id, String name, String description, boolean active,
                         int displayOrder, LocalDateTime createdAt, LocalDateTime updatedAt,
                         LocalDateTime deletedAt) {
        this(id, name, description, active, displayOrder, createdAt, updatedAt);
        this.deletedAt = deletedAt;
    }

    public void softDelete() {
        this.deletedAt = LocalDateTime.now();
        this.active = false;
    }

    public void restore() {
        this.deletedAt = null;
        this.active = true;
    }

    public void changeActiveStatus(boolean activeStatus) {
        this.active = activeStatus;
        if (activeStatus && this.deletedAt != null) {
            this.deletedAt = null;
        }
    }

    public void updateDetails(String newName, String newDescription, boolean newActive, int newDisplayOrder) {
        this.name = newName;
        this.description = newDescription;
        this.active = newActive;
        this.displayOrder = newDisplayOrder;
    }

    public boolean isDeleted() {
        return this.deletedAt != null;
    }

    public boolean isGatewayEligible() {
        if (this.name == null) {
            return false;
        }
        String lower = this.name.toLowerCase(Locale.ROOT);
        return lower.contains("tarjeta") || lower.contains("card") || lower.contains("yape");
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public int getDisplayOrder() { return displayOrder; }
    public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public LocalDateTime getDeletedAt() { return deletedAt; }
    public void setDeletedAt(LocalDateTime deletedAt) { this.deletedAt = deletedAt; }
}
