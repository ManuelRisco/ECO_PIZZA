package com.ecopizza.catalog.application.mapper;

import com.ecopizza.catalog.application.dto.PizzaCreateDTO;
import com.ecopizza.catalog.application.dto.PizzaDTO;
import com.ecopizza.catalog.domain.model.Category;
import com.ecopizza.catalog.domain.model.Pizza;

import java.util.List;

public class PizzaMapper {

    public PizzaDTO toDto(Pizza pizza) {
        if (pizza == null) {
            return null;
        }
        return new PizzaDTO(pizza);
    }

    public Pizza toEntity(PizzaCreateDTO pizzaCreateDTO) {
        if (pizzaCreateDTO == null) {
            return null;
        }
        Pizza pizza = new Pizza();
        if (pizzaCreateDTO.getCategoryId() != null) {
            Category category = new Category();
            category.setId(pizzaCreateDTO.getCategoryId());
            pizza.setCategory(category);
        }
        pizza.setName(pizzaCreateDTO.getName());
        pizza.setDescription(pizzaCreateDTO.getDescription());
        pizza.setImageUrl(pizzaCreateDTO.getImageUrl());
        pizza.setPrice(pizzaCreateDTO.getPrice());
        pizza.setIsAvailable(pizzaCreateDTO.getIsAvailable());
        pizza.setIsPopular(pizzaCreateDTO.getIsPopular());
        return pizza;
    }

    public List<PizzaDTO> toDtoList(List<Pizza> pizzas) {
        if (pizzas == null) {
            return List.of();
        }
        return pizzas.stream().map(this::toDto).toList();
    }

    public void updateEntityFromDto(PizzaCreateDTO pizzaDTO, Pizza pizza) {
        if (pizzaDTO == null || pizza == null) {
            return;
        }
        if (pizzaDTO.getCategoryId() != null) {
            if (pizza.getCategory() == null) {
                Category category = new Category();
                category.setId(pizzaDTO.getCategoryId());
                pizza.setCategory(category);
            } else if (!pizzaDTO.getCategoryId().equals(pizza.getCategory().getId())) {
                pizza.getCategory().setId(pizzaDTO.getCategoryId());
            }
        }
        pizza.setName(pizzaDTO.getName());
        pizza.setDescription(pizzaDTO.getDescription());
        pizza.setImageUrl(pizzaDTO.getImageUrl());
        pizza.setPrice(pizzaDTO.getPrice());
        pizza.setIsAvailable(pizzaDTO.getIsAvailable());
        pizza.setIsPopular(pizzaDTO.getIsPopular());
    }
}
