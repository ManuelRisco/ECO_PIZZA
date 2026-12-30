package com.ecopizza.finance.infrastructure.out.acl;

import com.ecopizza.catalog.domain.model.Extra;
import com.ecopizza.catalog.domain.model.Ingredient;
import com.ecopizza.catalog.domain.model.Pizza;
import com.ecopizza.catalog.domain.model.PizzaIngredient;
import com.ecopizza.catalog.domain.model.Size;
import com.ecopizza.catalog.domain.port.out.ExtraRepositoryPort;
import com.ecopizza.catalog.domain.port.out.IngredientRepositoryPort;
import com.ecopizza.catalog.domain.port.out.PizzaIngredientRepositoryPort;
import com.ecopizza.catalog.domain.port.out.PizzaRepositoryPort;
import com.ecopizza.catalog.domain.port.out.SizeRepositoryPort;
import com.ecopizza.finance.application.port.out.ProductionCatalogReadPort;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Component
public class ProductionCatalogAclAdapter implements ProductionCatalogReadPort {

    private final PizzaRepositoryPort pizzaRepository;
    private final PizzaIngredientRepositoryPort pizzaIngredientRepository;
    private final IngredientRepositoryPort ingredientRepository;
    private final SizeRepositoryPort sizeRepository;
    private final ExtraRepositoryPort extraRepository;

    public ProductionCatalogAclAdapter(PizzaRepositoryPort pizzaRepository,
                                       PizzaIngredientRepositoryPort pizzaIngredientRepository,
                                       IngredientRepositoryPort ingredientRepository,
                                       SizeRepositoryPort sizeRepository,
                                       ExtraRepositoryPort extraRepository) {
        this.pizzaRepository = pizzaRepository;
        this.pizzaIngredientRepository = pizzaIngredientRepository;
        this.ingredientRepository = ingredientRepository;
        this.sizeRepository = sizeRepository;
        this.extraRepository = extraRepository;
    }

    @Override
    public List<PizzaCatalogItem> findActivePizzas() {
        return pizzaRepository.findByDeletedAtIsNull().stream().map(this::toPizzaItem).toList();
    }

    @Override
    public Optional<PizzaCatalogItem> findPizzaById(Integer pizzaId) {
        return pizzaRepository.findById(pizzaId).map(this::toPizzaItem);
    }

    @Override
    public List<SizeCatalogItem> findActiveSizes() {
        return sizeRepository.findByDeletedAtIsNull().stream()
                .sorted(Comparator.comparing(s -> s.getDisplayOrder() != null ? s.getDisplayOrder() : s.getId()))
                .map(this::toSizeItem)
                .toList();
    }

    @Override
    public Optional<SizeCatalogItem> findSizeById(Integer sizeId) {
        return sizeRepository.findById(sizeId).map(this::toSizeItem);
    }

    @Override
    public List<ExtraCatalogItem> findActiveExtrasOrdered() {
        return extraRepository.findByDeletedAtIsNullOrderByDisplayOrderAsc().stream()
                .map(this::toExtraItem)
                .toList();
    }

    @Override
    public Optional<ExtraCatalogItem> findExtraById(Integer extraId) {
        return extraRepository.findById(extraId).map(this::toExtraItem);
    }

    @Override
    public List<IngredientCatalogItem> findActiveIngredients() {
        return ingredientRepository.findByDeletedAtIsNull().stream()
                .map(this::toIngredientItem)
                .toList();
    }

    @Override
    public List<IngredientCatalogItem> findAllIngredients() {
        return ingredientRepository.findAll().stream()
                .map(this::toIngredientItem)
                .toList();
    }

    @Override
    public List<PizzaRecipeItemSnapshot> findAllRecipes() {
        return pizzaIngredientRepository.findAll().stream()
                .filter(pi -> pi.getId() != null && pi.getId().getPizzaId() != null)
                .map(this::toRecipeSnapshot)
                .toList();
    }

    @Override
    public List<PizzaRecipeItemSnapshot> findRecipeByPizzaId(Integer pizzaId) {
        return pizzaIngredientRepository.findByPizzaId(pizzaId).stream()
                .map(this::toRecipeSnapshot)
                .toList();
    }

    private PizzaCatalogItem toPizzaItem(Pizza p) {
        return new PizzaCatalogItem(
                p.getId(),
                p.getName(),
                p.getCategory() != null ? p.getCategory().getName() : "Sin categor\u00eda",
                p.getImageUrl(),
                p.getPrice(),
                p.getIsAvailable()
        );
    }

    private SizeCatalogItem toSizeItem(Size s) {
        return new SizeCatalogItem(
                s.getId(),
                s.getName(),
                s.getExtraCost(),
                s.getRecipeMultiplier(),
                s.getStockQuantity() != null ? s.getStockQuantity() : 0,
                s.getDisplayOrder()
        );
    }

    private ExtraCatalogItem toExtraItem(Extra e) {
        return new ExtraCatalogItem(
                e.getId(),
                e.getName(),
                e.getCategory() != null ? e.getCategory().name() : null,
                e.getImageUrl(),
                e.getPrice(),
                e.getUnitCost(),
                e.getStockQuantity() != null ? e.getStockQuantity() : 0,
                Boolean.TRUE.equals(e.getIsAvailable())
        );
    }

    private IngredientCatalogItem toIngredientItem(Ingredient i) {
        return new IngredientCatalogItem(
                i.getId(),
                i.getName(),
                i.getUnit(),
                i.getStockQuantity(),
                i.getUnitCost() != null ? i.getUnitCost() : BigDecimal.ZERO,
                i.getExtraPortionQuantity(),
                i.getExtraCost(),
                i.isAvailable(),
                i.getDeletedAt() != null
        );
    }

    private PizzaRecipeItemSnapshot toRecipeSnapshot(PizzaIngredient pi) {
        return new PizzaRecipeItemSnapshot(
                pi.getId() != null ? pi.getId().getPizzaId() : null,
                pi.getId() != null ? pi.getId().getIngredientId() : null,
                pi.getQuantity()
        );
    }
}
