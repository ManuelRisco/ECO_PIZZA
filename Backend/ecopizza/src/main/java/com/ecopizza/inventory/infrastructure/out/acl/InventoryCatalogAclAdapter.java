package com.ecopizza.inventory.infrastructure.out.acl;

import com.ecopizza.catalog.domain.model.Extra;
import com.ecopizza.catalog.domain.model.Ingredient;
import com.ecopizza.catalog.domain.model.Pizza;
import com.ecopizza.catalog.domain.model.Size;
import com.ecopizza.catalog.domain.port.out.ExtraRepositoryPort;
import com.ecopizza.catalog.domain.port.out.IngredientRepositoryPort;
import com.ecopizza.catalog.domain.port.out.PizzaIngredientRepositoryPort;
import com.ecopizza.catalog.domain.port.out.PizzaRepositoryPort;
import com.ecopizza.catalog.domain.port.out.SizeRepositoryPort;
import com.ecopizza.inventory.application.port.out.InventoryCatalogPort;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Component
public class InventoryCatalogAclAdapter implements InventoryCatalogPort {

    private final IngredientRepositoryPort ingredientRepository;
    private final ExtraRepositoryPort extraRepository;
    private final SizeRepositoryPort sizeRepository;
    private final PizzaRepositoryPort pizzaRepository;
    private final PizzaIngredientRepositoryPort pizzaIngredientRepository;

    public InventoryCatalogAclAdapter(IngredientRepositoryPort ingredientRepository,
                                      ExtraRepositoryPort extraRepository,
                                      SizeRepositoryPort sizeRepository,
                                      PizzaRepositoryPort pizzaRepository,
                                      PizzaIngredientRepositoryPort pizzaIngredientRepository) {
        this.ingredientRepository = ingredientRepository;
        this.extraRepository = extraRepository;
        this.sizeRepository = sizeRepository;
        this.pizzaRepository = pizzaRepository;
        this.pizzaIngredientRepository = pizzaIngredientRepository;
    }

    @Override
    public List<IngredientStock> findActiveIngredients() {
        return ingredientRepository.findByDeletedAtIsNull().stream().map(this::toIngredientStock).toList();
    }

    @Override
    public List<IngredientStock> findAllIngredients() {
        return ingredientRepository.findAll().stream().map(this::toIngredientStock).toList();
    }

    @Override
    public Optional<IngredientStock> findIngredientById(Integer id) {
        return ingredientRepository.findById(id).map(this::toIngredientStock);
    }

    @Override
    public Optional<IngredientStock> findIngredientByIdWithLock(Integer id) {
        Optional<Ingredient> locked = ingredientRepository.findByIdWithLock(id);
        return (locked != null && locked.isPresent() ? locked : ingredientRepository.findById(id))
                .map(this::toIngredientStock);
    }

    @Override
    public void updateIngredientStock(Integer id, BigDecimal newStock, BigDecimal optionalUnitCost, BigDecimal optionalMinStock) {
        ingredientRepository.findById(id).ifPresent(ing -> {
            ing.setStockQuantity(newStock);
            if (optionalUnitCost != null) {
                ing.setUnitCost(optionalUnitCost);
            }
            if (optionalMinStock != null) {
                ing.setMinStock(optionalMinStock);
            }
            ingredientRepository.save(ing);
        });
    }

    @Override
    public List<ExtraStock> findActiveExtrasOrdered() {
        return extraRepository.findByDeletedAtIsNullOrderByDisplayOrderAsc().stream().map(this::toExtraStock).toList();
    }

    @Override
    public List<ExtraStock> findAllExtras() {
        return extraRepository.findAll().stream().map(this::toExtraStock).toList();
    }

    @Override
    public Optional<ExtraStock> findExtraById(Integer id) {
        return extraRepository.findById(id).map(this::toExtraStock);
    }

    @Override
    public Optional<ExtraStock> findExtraByIdWithLock(Integer id) {
        Optional<Extra> locked = extraRepository.findByIdWithLock(id);
        return (locked != null && locked.isPresent() ? locked : extraRepository.findById(id))
                .map(this::toExtraStock);
    }

    @Override
    public void updateExtraStock(Integer id, int newStock, BigDecimal optionalUnitCost, Integer optionalMinStock) {
        extraRepository.findById(id).ifPresent(ext -> {
            ext.setStockQuantity(newStock);
            if (optionalUnitCost != null) {
                ext.setUnitCost(optionalUnitCost);
            }
            if (optionalMinStock != null) {
                ext.setMinStock(optionalMinStock);
            }
            extraRepository.save(ext);
        });
    }

    @Override
    public List<SizeStock> findActiveSizes() {
        return sizeRepository.findByDeletedAtIsNull().stream().map(this::toSizeStock).toList();
    }

    @Override
    public List<SizeStock> findAllSizes() {
        return sizeRepository.findAll().stream().map(this::toSizeStock).toList();
    }

    @Override
    public Optional<SizeStock> findSizeById(Integer id) {
        return sizeRepository.findById(id).map(this::toSizeStock);
    }

    @Override
    public Optional<SizeStock> findSizeByIdWithLock(Integer id) {
        Optional<Size> locked = sizeRepository.findByIdWithLock(id);
        return (locked != null && locked.isPresent() ? locked : sizeRepository.findById(id))
                .map(this::toSizeStock);
    }

    @Override
    public Optional<SizeStock> findFirstActiveDefaultSize() {
        return sizeRepository.findByDeletedAtIsNull().stream()
                .min(Comparator.comparing(s -> s.getDisplayOrder() != null ? s.getDisplayOrder() : s.getId()))
                .map(this::toSizeStock);
    }

    @Override
    public void updateSizeStock(Integer id, int newStock, Integer optionalMinStock) {
        sizeRepository.findById(id).ifPresent(sz -> {
            sz.setStockQuantity(newStock);
            if (optionalMinStock != null) {
                sz.setMinStock(optionalMinStock);
            }
            sizeRepository.save(sz);
        });
    }

    @Override
    public List<PizzaSnapshot> findAllPizzas() {
        return pizzaRepository.findAll().stream().map(this::toPizzaSnapshot).toList();
    }

    @Override
    public Optional<PizzaSnapshot> findPizzaById(Integer id) {
        return pizzaRepository.findById(id).map(this::toPizzaSnapshot);
    }

    @Override
    public List<RecipeIngredientLine> findPizzaRecipe(Integer pizzaId) {
        return pizzaIngredientRepository.findByPizzaId(pizzaId).stream()
                .filter(pi -> pi.getId() != null && pi.getId().getIngredientId() != null)
                .map(pi -> new RecipeIngredientLine(pi.getId().getIngredientId(), pi.getQuantity()))
                .toList();
    }

    private IngredientStock toIngredientStock(Ingredient ing) {
        return new IngredientStock(
                ing.getId(),
                ing.getName(),
                ing.getUnit(),
                ing.getStockQuantity() != null ? ing.getStockQuantity() : BigDecimal.ZERO,
                ing.getMinStock() != null ? ing.getMinStock() : BigDecimal.ZERO,
                ing.getUnitCost() != null ? ing.getUnitCost() : BigDecimal.ZERO,
                ing.getExtraPortionQuantity(),
                ing.isAvailable());
    }

    private ExtraStock toExtraStock(Extra ext) {
        return new ExtraStock(
                ext.getId(),
                ext.getName(),
                ext.getStockQuantity() != null ? ext.getStockQuantity() : 0,
                ext.getMinStock() != null ? ext.getMinStock() : 5,
                ext.getUnitCost() != null ? ext.getUnitCost() : BigDecimal.ZERO,
                Boolean.TRUE.equals(ext.getIsAvailable()),
                ext.getDeletedAt() != null);
    }

    private SizeStock toSizeStock(Size sz) {
        return new SizeStock(
                sz.getId(),
                sz.getName(),
                sz.getStockQuantity() != null ? sz.getStockQuantity() : 0,
                sz.getMinStock() != null ? sz.getMinStock() : 10,
                sz.getRecipeMultiplier());
    }

    private PizzaSnapshot toPizzaSnapshot(Pizza pizza) {
        return new PizzaSnapshot(
                pizza.getId(),
                pizza.getName(),
                Boolean.TRUE.equals(pizza.getIsAvailable()),
                pizza.getDeletedAt() != null);
    }
}
