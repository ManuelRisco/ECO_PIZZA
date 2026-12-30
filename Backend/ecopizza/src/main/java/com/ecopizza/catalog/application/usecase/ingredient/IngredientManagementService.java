package com.ecopizza.catalog.application.usecase.ingredient;

import com.ecopizza.catalog.application.port.in.IngredientManagementUseCase;
import com.ecopizza.catalog.domain.model.Ingredient;
import com.ecopizza.catalog.domain.port.out.IngredientRepositoryPort;
import com.ecopizza.shared.domain.port.out.CachePort;
import com.ecopizza.shared.domain.port.out.TransactionPort;

import java.util.List;
import java.util.Optional;

public class IngredientManagementService implements IngredientManagementUseCase {

    private static final String CACHE_INGREDIENTS = "ingredients";
    private static final String CACHE_PIZZAS = "pizzas";
    private static final List<String> AFFECTED_CACHES = List.of(CACHE_INGREDIENTS, CACHE_PIZZAS);

    private final IngredientRepositoryPort ingredientRepository;
    private final TransactionPort transactionPort;
    private final CachePort cachePort;

    public IngredientManagementService(IngredientRepositoryPort ingredientRepository,
                                       TransactionPort transactionPort,
                                       CachePort cachePort) {
        this.ingredientRepository = ingredientRepository;
        this.transactionPort = transactionPort;
        this.cachePort = cachePort;
    }

    @Override
    public List<Ingredient> listarIngredientes() {
        return cachePort.getOrCompute(CACHE_INGREDIENTS, "all",
                () -> transactionPort.executeReadOnly(ingredientRepository::findByDeletedAtIsNull));
    }

    @Override
    public List<Ingredient> listarIngredientes(boolean includeDeleted) {
        return transactionPort.executeReadOnly(() -> includeDeleted
                ? ingredientRepository.findAll()
                : ingredientRepository.findByDeletedAtIsNull());
    }

    @Override
    public Optional<Ingredient> obtenerPorId(Integer id) {
        return transactionPort.executeReadOnly(() -> ingredientRepository.findById(id));
    }

    @Override
    public Ingredient crearIngrediente(Ingredient ingredient) {
        Ingredient saved = transactionPort.executeInTransaction(() -> {
            ingredient.validateName();

            Optional<Ingredient> existingOpt = ingredientRepository.findByName(ingredient.getName());
            if (existingOpt.isPresent()) {
                Ingredient existing = existingOpt.get();
                if (existing.getDeletedAt() != null) {
                    existing.reactivateFrom(ingredient);
                    return ingredientRepository.save(existing);
                }
                throw new IllegalArgumentException("El nombre del ingrediente ya está registrado.");
            }

            ingredient.initializeDefaults();
            return ingredientRepository.save(ingredient);
        });
        cachePort.evictAll(AFFECTED_CACHES);
        return saved;
    }

    @Override
    public Ingredient actualizarIngrediente(Integer id, Ingredient ingredientActualizado) {
        Ingredient saved = transactionPort.executeInTransaction(() -> {
            Optional<Ingredient> ingredientOpt = ingredientRepository.findById(id);
            if (ingredientOpt.isEmpty()) {
                return null;
            }
            Ingredient ingredient = ingredientOpt.get();

            if (ingredientActualizado.getName() != null
                    && !ingredient.getName().equals(ingredientActualizado.getName())
                    && ingredientRepository.existsByNameAndDeletedAtIsNull(ingredientActualizado.getName())) {
                throw new IllegalArgumentException("El nombre del ingrediente ya está registrado.");
            }

            if (ingredientActualizado.getName() != null) {
                ingredient.setName(ingredientActualizado.getName());
            }
            if (ingredientActualizado.getExtraCost() != null) {
                ingredient.setExtraCost(ingredientActualizado.getExtraCost());
            }
            ingredient.setAvailable(ingredientActualizado.isAvailable());
            if (ingredientActualizado.getUnit() != null && !ingredientActualizado.getUnit().isBlank()) {
                ingredient.setUnit(ingredientActualizado.getUnit());
            }
            if (ingredientActualizado.getStockQuantity() != null) {
                ingredient.setStockQuantity(ingredientActualizado.getStockQuantity());
            }
            if (ingredientActualizado.getMinStock() != null) {
                ingredient.setMinStock(ingredientActualizado.getMinStock());
            }
            if (ingredientActualizado.getUnitCost() != null) {
                ingredient.setUnitCost(ingredientActualizado.getUnitCost());
            }
            if (ingredientActualizado.getExtraPortionQuantity() != null) {
                ingredient.setExtraPortionQuantity(ingredientActualizado.getExtraPortionQuantity());
            }
            ingredient.setAllowAsExtra(ingredientActualizado.isAllowAsExtra());
            if (ingredientActualizado.getDeletedAt() != null) {
                ingredient.setDeletedAt(ingredientActualizado.getDeletedAt());
            }
            return ingredientRepository.save(ingredient);
        });
        cachePort.evictAll(AFFECTED_CACHES);
        return saved;
    }

    @Override
    public boolean eliminarIngrediente(Integer id) {
        boolean deleted = transactionPort.executeInTransaction(() -> {
            Optional<Ingredient> ingredientOpt = ingredientRepository.findById(id);
            if (ingredientOpt.isEmpty()) {
                return false;
            }
            Ingredient ingredient = ingredientOpt.get();
            ingredient.softDelete();
            ingredientRepository.save(ingredient);
            return true;
        });
        if (deleted) {
            cachePort.evictAll(AFFECTED_CACHES);
        }
        return deleted;
    }

    @Override
    public boolean restaurarIngrediente(Integer id) {
        boolean restored = transactionPort.executeInTransaction(() -> {
            Optional<Ingredient> ingredientOpt = ingredientRepository.findById(id);
            if (ingredientOpt.isEmpty()) {
                return false;
            }
            Ingredient ingredient = ingredientOpt.get();
            ingredient.restore();
            ingredientRepository.save(ingredient);
            return true;
        });
        if (restored) {
            cachePort.evictAll(AFFECTED_CACHES);
        }
        return restored;
    }

    @Override
    public boolean existsByName(String name) {
        return transactionPort.executeReadOnly(() -> ingredientRepository.existsByNameAndDeletedAtIsNull(name));
    }
}
