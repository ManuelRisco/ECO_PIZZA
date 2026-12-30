package com.ecopizza.catalog.domain;

import com.ecopizza.catalog.domain.model.Category;
import com.ecopizza.catalog.domain.model.Extra;
import com.ecopizza.catalog.domain.model.FavoriteId;
import com.ecopizza.catalog.domain.model.Ingredient;
import com.ecopizza.catalog.domain.model.Pizza;
import com.ecopizza.catalog.domain.model.PizzaIngredient;
import com.ecopizza.catalog.domain.model.PizzaIngredientId;
import com.ecopizza.catalog.domain.model.Promotion;
import com.ecopizza.catalog.domain.model.Size;
import com.ecopizza.shared.exception.BadRequestException;
import com.ecopizza.shared.settings.domain.model.DeliveryFeeSetting;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Dominio DDD Puro: Cat\u00e1logo, Promociones y Configuraci\u00f3n (Cero Spring)")
class CatalogDomainTest {

    @Test
    @DisplayName("Promotion calcula descuentos PERCENTAGE con tope, FIXED_AMOUNT y BUNDLE")
    void promotionDiscountModes() {
        Promotion pct = new Promotion();
        pct.setIsActive(true);
        pct.setStartDate(LocalDateTime.now().minusDays(1));
        pct.setEndDate(LocalDateTime.now().plusDays(1));
        pct.setDiscountType(Promotion.DiscountType.PERCENTAGE);
        pct.setDiscountValue(new BigDecimal("25"));
        pct.setMaxDiscount(new BigDecimal("15.00"));
        assertEquals(0, new BigDecimal("15.00").compareTo(pct.calculateDiscount(new BigDecimal("100.00"))));

        Promotion fixed = new Promotion();
        fixed.setIsActive(true);
        fixed.setStartDate(LocalDateTime.now().minusDays(1));
        fixed.setEndDate(LocalDateTime.now().plusDays(1));
        fixed.setDiscountType(Promotion.DiscountType.FIXED_AMOUNT);
        fixed.setDiscountValue(new BigDecimal("50.00"));
        assertEquals(0, new BigDecimal("35.00").compareTo(fixed.calculateDiscount(new BigDecimal("35.00"))));

        Promotion bundle = new Promotion();
        bundle.setIsActive(true);
        bundle.setStartDate(LocalDateTime.now().minusDays(1));
        bundle.setEndDate(LocalDateTime.now().plusDays(1));
        bundle.setDiscountType(Promotion.DiscountType.BUNDLE);
        bundle.setFinalPrice(new BigDecimal("49.90"));
        assertEquals(0, new BigDecimal("20.10").compareTo(bundle.calculateDiscount(new BigDecimal("70.00"))));
    }

    @Test
    @DisplayName("Promotion filtra descuento por tipo de \u00edtem aplicable (PIZZAS / EXTRAS) y valida l\u00edmites")
    void promotionItemFilteringAndLimits() {
        Promotion pizzaOnly = new Promotion();
        pizzaOnly.setName("Especial Primera Compra");
        pizzaOnly.setIsActive(true);
        pizzaOnly.setStartDate(LocalDateTime.now().minusDays(1));
        pizzaOnly.setEndDate(LocalDateTime.now().plusDays(1));
        pizzaOnly.setDiscountType(Promotion.DiscountType.PERCENTAGE);
        pizzaOnly.setDiscountValue(new BigDecimal("10"));
        pizzaOnly.setApplicableTo(Promotion.ApplicableTo.PIZZAS);
        pizzaOnly.setUsageLimit(5);
        pizzaOnly.setUsageCount(4);

        assertTrue(pizzaOnly.isFirstPurchasePromotion());
        assertTrue(pizzaOnly.canBeUsed());

        List<Map<String, Object>> items = List.of(
                Map.of("type", "pizza", "unitPrice", 40, "quantity", 1),
                Map.of("type", "extra", "unitPrice", 10, "quantity", 2)
        );
        BigDecimal discount = pizzaOnly.calculateDiscountForItems(items, new BigDecimal("60.00"));
        assertEquals(0, new BigDecimal("4.00").compareTo(discount));

        pizzaOnly.incrementUsageCount();
        assertFalse(pizzaOnly.canBeUsed());
    }

    @Test
    @DisplayName("Pizza, Size, Ingredient, PizzaIngredient, Category y Extra mantienen invariantes de dominio")
    void catalogAggregateInvariants() {
        Category cat = new Category();
        assertThrows(IllegalArgumentException.class, cat::validateName);
        cat.updateDetails("Cl\u00e1sicas", "Descripci\u00f3n", 1);
        cat.softDelete();
        assertTrue(cat.isDeleted());
        cat.restore();
        assertFalse(cat.isDeleted());

        Size size = new Size();
        size.setExtraCost(new BigDecimal("-5.00"));
        assertThrows(IllegalArgumentException.class, size::validatePricing);
        size.setExtraCost(new BigDecimal("12.00"));
        size.setRecipeMultiplier(new BigDecimal("1.50"));
        size.validatePricing();

        Pizza pizza = new Pizza();
        pizza.setName("Pepperoni");
        pizza.setPrice(new BigDecimal("38.00"));
        assertEquals(new BigDecimal("50.00"), pizza.calculateSalePriceForSize(size));
        assertEquals(new BigDecimal("50.00"), pizza.calculateMarginPercent(new BigDecimal("19.00")));

        Ingredient ing = new Ingredient();
        ing.setName("Pepperoni");
        ing.setAvailable(true);
        ing.setAllowAsExtra(true);
        ing.setExtraPortionQuantity(new BigDecimal("40.00"));
        ing.setStockQuantity(new BigDecimal("200.00"));
        assertTrue(ing.canBeOrderedAsExtra());
        assertEquals(5, ing.maxProducibleUnitsForQuantity(new BigDecimal("40.00")));

        PizzaIngredient pi = new PizzaIngredient();
        pi.setQuantity(BigDecimal.ZERO);
        pi.ensurePositiveQuantity();
        assertEquals(new BigDecimal("50.00"), pi.getQuantity());
        assertEquals(new BigDecimal("75.00"), pi.scaledQuantity(new BigDecimal("1.50")));

        Extra extra = new Extra("Gaseosa", "1.5L", null, new BigDecimal("10.00"), Extra.ExtraCategory.BEBIDA);
        extra.initializeDefaults();
        extra.setUnitCost(new BigDecimal("4.00"));
        extra.setStockQuantity(8);
        assertTrue(extra.hasStock());
        assertEquals(new BigDecimal("60.00"), extra.calculateProfitMarginPercent());

        assertEquals(new FavoriteId(1, 2), new FavoriteId(1, 2));
        assertEquals(new PizzaIngredientId(10, 20), new PizzaIngredientId(10, 20));
    }

    @Test
    @DisplayName("DeliveryFeeSetting valida l\u00edmites y normaliza a 2 decimales")
    void deliveryFeeSettingDomainRules() {
        assertThrows(BadRequestException.class, () -> DeliveryFeeSetting.normalizeAndValidate(null));
        assertThrows(BadRequestException.class, () -> DeliveryFeeSetting.normalizeAndValidate(new BigDecimal("-0.01")));
        assertThrows(BadRequestException.class, () -> DeliveryFeeSetting.normalizeAndValidate(new BigDecimal("500.01")));
        assertEquals(new BigDecimal("7.50"), DeliveryFeeSetting.normalizeAndValidate(new BigDecimal("7.5")));
        assertEquals(DeliveryFeeSetting.DEFAULT_DELIVERY_FEE, DeliveryFeeSetting.parseOrDefault("invalid"));
    }
}
