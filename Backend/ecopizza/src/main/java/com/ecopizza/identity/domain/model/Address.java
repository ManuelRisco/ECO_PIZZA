package com.ecopizza.identity.domain.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class Address {

    private Integer id;
    private Integer userId;
    private String line1;
    private String city;
    private String district;
    private String reference;
    private Boolean isDefault;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;

    public Address() {
    }

    public Address(Integer id, Integer userId, String line1, String city, String district,
                   String reference, Boolean isDefault, LocalDateTime createdAt,
                   LocalDateTime updatedAt, LocalDateTime deletedAt) {
        this.id = id;
        this.userId = userId;
        this.line1 = line1;
        this.city = city;
        this.district = district;
        this.reference = reference;
        this.isDefault = isDefault;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.deletedAt = deletedAt;
    }

    public void normalizeFields() {
        if (this.line1 != null) {
            this.line1 = this.line1.trim().replaceAll("\\s+", " ");
        }
        if (this.city != null) {
            this.city = this.city.trim().replaceAll("\\s+", " ");
        } else {
            this.city = "Lima";
        }
        if (this.district != null) {
            this.district = this.district.trim().replaceAll("\\s+", " ");
        }
        if (this.reference != null) {
            String ref = this.reference.trim();
            this.reference = ref.isEmpty() ? null : ref;
        }
        if (this.isDefault == null) {
            this.isDefault = false;
        }
    }

    public String normalizedSignature() {
        String l = line1 != null ? line1.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT) : "";
        String c = city != null ? city.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT) : "";
        String d = district != null ? district.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT) : "";
        return l + "|" + c + "|" + d;
    }

    public void softDelete() {
        this.deletedAt = LocalDateTime.now();
    }

    public boolean isActive() {
        return this.deletedAt == null;
    }

    public boolean belongsTo(Integer actorUserId) {
        return actorUserId != null && actorUserId.equals(this.userId);
    }

    public String toFormattedUpperText() {
        List<String> parts = new ArrayList<>();
        if (line1 != null && !line1.isBlank()) parts.add(line1.trim());
        if (district != null && !district.isBlank()) parts.add(district.trim());
        if (city != null && !city.isBlank()) parts.add(city.trim());
        return parts.isEmpty() ? null : String.join(", ", parts).toUpperCase(Locale.ROOT);
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Integer getUserId() { return userId; }
    public void setUserId(Integer userId) { this.userId = userId; }
    public String getLine1() { return line1; }
    public void setLine1(String line1) { this.line1 = line1; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getDistrict() { return district; }
    public void setDistrict(String district) { this.district = district; }
    public String getReference() { return reference; }
    public void setReference(String reference) { this.reference = reference; }
    public Boolean getIsDefault() { return isDefault; }
    public void setIsDefault(Boolean isDefault) { this.isDefault = isDefault; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public LocalDateTime getDeletedAt() { return deletedAt; }
    public void setDeletedAt(LocalDateTime deletedAt) { this.deletedAt = deletedAt; }
}
