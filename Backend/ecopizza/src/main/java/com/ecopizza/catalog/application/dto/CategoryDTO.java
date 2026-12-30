package com.ecopizza.catalog.application.dto;

import com.ecopizza.catalog.domain.model.Category;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class CategoryDTO {
    private Integer id;
    private String name;
    private String description;
    private Integer displayOrder;
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;

    public CategoryDTO(Category category) {
        this.id = category.getId();
        this.name = category.getName();
        this.description = category.getDescription();
        this.displayOrder = category.getDisplayOrder();
        this.updatedAt = category.getUpdatedAt();
        this.deletedAt = category.getDeletedAt();
    }
}
