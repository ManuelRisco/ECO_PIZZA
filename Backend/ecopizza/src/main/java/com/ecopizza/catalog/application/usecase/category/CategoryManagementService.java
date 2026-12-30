package com.ecopizza.catalog.application.usecase.category;

import com.ecopizza.catalog.application.port.in.CategoryManagementUseCase;
import com.ecopizza.catalog.domain.model.Category;
import com.ecopizza.catalog.domain.port.out.CategoryRepositoryPort;
import com.ecopizza.catalog.domain.port.out.PizzaRepositoryPort;
import com.ecopizza.shared.domain.port.out.CachePort;
import com.ecopizza.shared.domain.port.out.TransactionPort;

import java.util.List;
import java.util.Optional;

public class CategoryManagementService implements CategoryManagementUseCase {

    private static final String CACHE_CATEGORIES = "categories";

    private final CategoryRepositoryPort categoryRepository;
    private final PizzaRepositoryPort pizzaRepository;
    private final TransactionPort transactionPort;
    private final CachePort cachePort;

    public CategoryManagementService(CategoryRepositoryPort categoryRepository,
                                     PizzaRepositoryPort pizzaRepository,
                                     TransactionPort transactionPort,
                                     CachePort cachePort) {
        this.categoryRepository = categoryRepository;
        this.pizzaRepository = pizzaRepository;
        this.transactionPort = transactionPort;
        this.cachePort = cachePort;
    }

    @Override
    public List<Category> listarCategorias() {
        return cachePort.getOrCompute(CACHE_CATEGORIES, "all",
                () -> transactionPort.executeReadOnly(categoryRepository::findByDeletedAtIsNull));
    }

    @Override
    public List<Category> listarTodasCategorias(boolean includeDeleted) {
        return transactionPort.executeReadOnly(() -> includeDeleted
                ? categoryRepository.findAll()
                : categoryRepository.findByDeletedAtIsNull());
    }

    @Override
    public Optional<Category> obtenerPorId(Integer id) {
        return transactionPort.executeReadOnly(() -> categoryRepository.findById(id));
    }

    @Override
    public Category crearCategoria(Category category) {
        Category saved = transactionPort.executeInTransaction(() -> {
            category.validateName();

            Optional<Category> existingOpt = categoryRepository.findByName(category.getName());
            if (existingOpt.isPresent()) {
                Category existing = existingOpt.get();
                if (existing.isDeleted()) {
                    existing.reactivate(category.getDescription(), category.getDisplayOrder());
                    return categoryRepository.save(existing);
                }
                throw new IllegalArgumentException("El nombre de la categoría ya está registrado.");
            }
            return categoryRepository.save(category);
        });
        cachePort.evictAll(CACHE_CATEGORIES);
        return saved;
    }

    @Override
    public Category actualizarCategoria(Integer id, Category categoryActualizada) {
        Category saved = transactionPort.executeInTransaction(() -> {
            categoryActualizada.validateName();

            Optional<Category> categoryOpt = categoryRepository.findById(id);
            if (categoryOpt.isEmpty()) {
                return null;
            }
            Category category = categoryOpt.get();
            if (!category.getName().equals(categoryActualizada.getName())
                    && categoryRepository.existsByNameAndDeletedAtIsNull(categoryActualizada.getName())) {
                throw new IllegalArgumentException("El nombre de la categoría ya está registrado.");
            }
            category.updateDetails(
                    categoryActualizada.getName(),
                    categoryActualizada.getDescription(),
                    categoryActualizada.getDisplayOrder());
            if (categoryActualizada.getDeletedAt() != null) {
                category.setDeletedAt(categoryActualizada.getDeletedAt());
            }
            return categoryRepository.save(category);
        });
        cachePort.evictAll(CACHE_CATEGORIES);
        return saved;
    }

    @Override
    public boolean eliminarCategoria(Integer id) {
        boolean deleted = transactionPort.executeInTransaction(() -> {
            Optional<Category> categoryOpt = categoryRepository.findById(id);
            if (categoryOpt.isEmpty()) {
                return false;
            }
            if (pizzaRepository.existsByCategoryIdAndDeletedAtIsNull(id)) {
                throw new IllegalStateException(
                        "No se puede eliminar la categoría porque está en uso por una pizza activa.");
            }
            Category category = categoryOpt.get();
            category.softDelete();
            categoryRepository.save(category);
            return true;
        });
        if (deleted) {
            cachePort.evictAll(CACHE_CATEGORIES);
        }
        return deleted;
    }

    @Override
    public boolean restaurarCategoria(Integer id) {
        boolean restored = transactionPort.executeInTransaction(() -> {
            Optional<Category> categoryOpt = categoryRepository.findById(id);
            if (categoryOpt.isEmpty()) {
                return false;
            }
            Category category = categoryOpt.get();
            category.restore();
            categoryRepository.save(category);
            return true;
        });
        if (restored) {
            cachePort.evictAll(CACHE_CATEGORIES);
        }
        return restored;
    }

    @Override
    public boolean existsByName(String name) {
        return transactionPort.executeReadOnly(() -> categoryRepository.existsByNameAndDeletedAtIsNull(name));
    }
}
