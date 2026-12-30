package com.ecopizza.catalog.domain.model;

import java.time.LocalDateTime;

public class Category {

    private Integer id;
    private String name;
    private String description;
    private Integer displayOrder = 0;
    private LocalDateTime createdAt = LocalDateTime.now();
    private LocalDateTime updatedAt = LocalDateTime.now();
    private LocalDateTime deletedAt;

    public Category() {
    }

    public Category(Integer id, String name, String description, Integer displayOrder,
                    LocalDateTime createdAt, LocalDateTime updatedAt, LocalDateTime deletedAt) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.displayOrder = displayOrder != null ? displayOrder : 0;
        this.createdAt = createdAt != null ? createdAt : LocalDateTime.now();
        this.updatedAt = updatedAt != null ? updatedAt : LocalDateTime.now();
        this.deletedAt = deletedAt;
    }

    public void validateName() {
        if (this.name == null || this.name.trim().isEmpty()) {
            throw new IllegalArgumentException("Debe ingresar un nombre válido para la categoría.");
        }
    }

    public boolean isDeleted() {
        return this.deletedAt != null;
    }

    public void updateDetails(String name, String description, Integer displayOrder) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Debe ingresar un nombre válido para la categoría.");
        }
        this.name = name;
        this.description = description;
        this.displayOrder = displayOrder;
        this.updatedAt = LocalDateTime.now();
    }

    public void reactivate(String description, Integer displayOrder) {
        this.deletedAt = null;
        this.description = description;
        this.displayOrder = displayOrder;
        this.updatedAt = LocalDateTime.now();
    }

    public void softDelete() {
        this.deletedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    public void restore() {
        this.deletedAt = null;
        this.updatedAt = LocalDateTime.now();
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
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

    public Integer getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(Integer displayOrder) {
        this.displayOrder = displayOrder;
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
