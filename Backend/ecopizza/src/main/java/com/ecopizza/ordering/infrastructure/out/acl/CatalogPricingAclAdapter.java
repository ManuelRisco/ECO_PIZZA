package com.ecopizza.ordering.infrastructure.out.acl;

import com.ecopizza.catalog.application.port.in.ExtraManagementUseCase;
import com.ecopizza.catalog.application.port.in.IngredientManagementUseCase;
import com.ecopizza.catalog.application.port.in.PizzaManagementUseCase;
import com.ecopizza.catalog.application.port.in.SizeManagementUseCase;
import com.ecopizza.catalog.domain.model.Extra;
import com.ecopizza.catalog.domain.model.Pizza;
import com.ecopizza.catalog.domain.model.Size;
import com.ecopizza.ordering.application.port.out.OrderingCatalogPricingPort;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Optional;

@Component
public class CatalogPricingAclAdapter implements OrderingCatalogPricingPort {

    private final PizzaManagementUseCase pizzaUseCase;
    private final SizeManagementUseCase sizeUseCase;
    private final ExtraManagementUseCase extraUseCase;
    private final IngredientManagementUseCase ingredientUseCase;

    public CatalogPricingAclAdapter(PizzaManagementUseCase pizzaUseCase,
                                    SizeManagementUseCase sizeUseCase,
                                    ExtraManagementUseCase extraUseCase,
                                    IngredientManagementUseCase ingredientUseCase) {
        this.pizzaUseCase = pizzaUseCase;
        this.sizeUseCase = sizeUseCase;
        this.extraUseCase = extraUseCase;
        this.ingredientUseCase = ingredientUseCase;
    }

    @Override
    public BigDecimal getPizzaBasePrice(Integer pizzaId) {
        Pizza pizza = pizzaUseCase.obtenerPorId(pizzaId)
                .orElseThrow(() -> new IllegalArgumentException("Pizza no encontrada"));
        return pizza.getPrice();
    }

    @Override
    public BigDecimal getSizeExtraCost(Integer sizeId) {
        if (sizeId == null) {
            return BigDecimal.ZERO;
        }
        Size size = sizeUseCase.obtenerPorId(sizeId)
                .orElseThrow(() -> new IllegalArgumentException("Tama\u00f1o no encontrado"));
        return size.getExtraCost();
    }

    @Override
    public BigDecimal getExtraPrice(Integer extraId) {
        Extra extra = extraUseCase.obtenerPorId(extraId)
                .orElseThrow(() -> new IllegalArgumentException("Extra no encontrado"));
        return extra.getPrice();
    }

    @Override
    public Optional<ExtraIngredientSnapshot> findIngredientSnapshot(Integer ingredientId) {
        if (ingredientId == null) {
            return Optional.empty();
        }
        return ingredientUseCase.obtenerPorId(ingredientId)
                .map(ing -> new ExtraIngredientSnapshot(
                        ing.getId(),
                        ing.getName(),
                        ing.getExtraCost() != null ? ing.getExtraCost() : BigDecimal.ZERO));
    }
}
