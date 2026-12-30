package com.ecopizza.catalog.application.mapper;

import com.ecopizza.catalog.application.dto.CategoryDTO;
import com.ecopizza.catalog.domain.model.Category;

import java.util.List;

public class CategoryMapper {

    public CategoryDTO toDto(Category category) {
        if (category == null) {
            return null;
        }
        return new CategoryDTO(category);
    }

    public Category toEntity(CategoryDTO categoryDTO) {
        if (categoryDTO == null) {
            return null;
        }
        Category category = new Category();
        category.setId(categoryDTO.getId());
        category.setName(categoryDTO.getName());
        category.setDescription(categoryDTO.getDescription());
        if (categoryDTO.getDisplayOrder() != null) {
            category.setDisplayOrder(categoryDTO.getDisplayOrder());
        }
        if (categoryDTO.getUpdatedAt() != null) {
            category.setUpdatedAt(categoryDTO.getUpdatedAt());
        }
        category.setDeletedAt(categoryDTO.getDeletedAt());
        return category;
    }

    public List<CategoryDTO> toDtoList(List<Category> categories) {
        if (categories == null) {
            return List.of();
        }
        return categories.stream().map(this::toDto).toList();
    }

    public void updateEntityFromDto(CategoryDTO categoryDTO, Category category) {
        if (categoryDTO == null || category == null) {
            return;
        }
        category.setName(categoryDTO.getName());
        category.setDescription(categoryDTO.getDescription());
        if (categoryDTO.getDisplayOrder() != null) {
            category.setDisplayOrder(categoryDTO.getDisplayOrder());
        }
        if (categoryDTO.getUpdatedAt() != null) {
            category.setUpdatedAt(categoryDTO.getUpdatedAt());
        }
        if (categoryDTO.getDeletedAt() != null) {
            category.setDeletedAt(categoryDTO.getDeletedAt());
        }
    }
}
