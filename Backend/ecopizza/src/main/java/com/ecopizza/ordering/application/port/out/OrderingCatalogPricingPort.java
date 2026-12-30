package com.ecopizza.ordering.application.port.out;

import java.math.BigDecimal;
import java.util.Optional;

public interface OrderingCatalogPricingPort {

    record ExtraIngredientSnapshot(Integer id, String name, BigDecimal extraCost) {}

    BigDecimal getPizzaBasePrice(Integer pizzaId);

    BigDecimal getSizeExtraCost(Integer sizeId);

    BigDecimal getExtraPrice(Integer extraId);

    Optional<ExtraIngredientSnapshot> findIngredientSnapshot(Integer ingredientId);
}
