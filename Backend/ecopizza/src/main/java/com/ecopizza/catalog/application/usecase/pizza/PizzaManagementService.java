package com.ecopizza.catalog.application.usecase.pizza;

import com.ecopizza.catalog.application.port.in.PizzaManagementUseCase;
import com.ecopizza.catalog.domain.model.Pizza;
import com.ecopizza.catalog.domain.port.out.CategoryRepositoryPort;
import com.ecopizza.catalog.domain.port.out.PizzaRepositoryPort;
import com.ecopizza.shared.domain.port.out.CachePort;
import com.ecopizza.shared.domain.port.out.TransactionPort;
import com.ecopizza.shared.domain.valueobject.PageQuery;
import com.ecopizza.shared.domain.valueobject.PageResult;

import java.util.List;
import java.util.Optional;

public class PizzaManagementService implements PizzaManagementUseCase {

    private static final String CACHE_PIZZAS = "pizzas";

    private final PizzaRepositoryPort pizzaRepository;
    private final CategoryRepositoryPort categoryRepository;
    private final TransactionPort transactionPort;
    private final CachePort cachePort;

    public PizzaManagementService(PizzaRepositoryPort pizzaRepository,
                                  CategoryRepositoryPort categoryRepository,
                                  TransactionPort transactionPort,
                                  CachePort cachePort) {
        this.pizzaRepository = pizzaRepository;
        this.categoryRepository = categoryRepository;
        this.transactionPort = transactionPort;
        this.cachePort = cachePort;
    }

    @Override
    public List<Pizza> listarPizzas() {
        return cachePort.getOrCompute(CACHE_PIZZAS, "all",
                () -> transactionPort.executeReadOnly(pizzaRepository::findByDeletedAtIsNull));
    }

    @Override
    public List<Pizza> listarPizzas(boolean includeDeleted) {
        return transactionPort.executeReadOnly(() -> includeDeleted
                ? pizzaRepository.findAll()
                : pizzaRepository.findByDeletedAtIsNull());
    }

    @Override
    public PageResult<Pizza> listarPizzasPaginadas(boolean includeDeleted, PageQuery query) {
        return transactionPort.executeReadOnly(() -> includeDeleted
                ? pizzaRepository.findAll(query)
                : pizzaRepository.findByDeletedAtIsNull(query));
    }

    @Override
    public Optional<Pizza> obtenerPorId(Integer id) {
        return transactionPort.executeReadOnly(() -> pizzaRepository.findById(id));
    }

    @Override
    public Pizza crearPizza(Pizza pizza) {
        Pizza saved = transactionPort.executeInTransaction(() -> {
            pizza.validateRequiredFields();
            if (pizza.getCategory() == null || pizza.getCategory().getId() == null
                    || !categoryRepository.existsById(pizza.getCategory().getId())) {
                throw new IllegalArgumentException("Categoría no encontrada");
            }
            return pizzaRepository.save(pizza);
        });
        cachePort.evictAll(CACHE_PIZZAS);
        return saved;
    }

    @Override
    public Pizza actualizarPizza(Integer id, Pizza pizzaActualizada) {
        Pizza saved = transactionPort.executeInTransaction(() -> {
            pizzaActualizada.validateRequiredFields();
            if (pizzaActualizada.getCategory() == null || pizzaActualizada.getCategory().getId() == null
                    || !categoryRepository.existsById(pizzaActualizada.getCategory().getId())) {
                throw new IllegalArgumentException("Categoría no encontrada");
            }

            Optional<Pizza> pizzaOpt = pizzaRepository.findById(id);
            if (pizzaOpt.isEmpty()) {
                return null;
            }
            Pizza pizza = pizzaOpt.get();
            pizza.setCategory(pizzaActualizada.getCategory());
            pizza.setName(pizzaActualizada.getName());
            pizza.setDescription(pizzaActualizada.getDescription());
            pizza.setImageUrl(pizzaActualizada.getImageUrl());
            pizza.setPrice(pizzaActualizada.getPrice());
            pizza.setIsAvailable(pizzaActualizada.getIsAvailable());
            pizza.setIsPopular(pizzaActualizada.getIsPopular());
            pizza.setDeletedAt(pizzaActualizada.getDeletedAt());
            return pizzaRepository.save(pizza);
        });
        cachePort.evictAll(CACHE_PIZZAS);
        return saved;
    }

    @Override
    public boolean eliminarPizza(Integer id) {
        boolean deleted = transactionPort.executeInTransaction(() -> {
            Optional<Pizza> pizzaOpt = pizzaRepository.findById(id);
            if (pizzaOpt.isEmpty()) {
                return false;
            }
            Pizza pizza = pizzaOpt.get();
            pizza.softDelete();
            pizzaRepository.save(pizza);
            return true;
        });
        if (deleted) {
            cachePort.evictAll(CACHE_PIZZAS);
        }
        return deleted;
    }

    @Override
    public boolean restaurarPizza(Integer id) {
        boolean restored = transactionPort.executeInTransaction(() -> {
            Optional<Pizza> pizzaOpt = pizzaRepository.findById(id);
            if (pizzaOpt.isEmpty()) {
                return false;
            }
            Pizza pizza = pizzaOpt.get();
            pizza.restore();
            pizzaRepository.save(pizza);
            return true;
        });
        if (restored) {
            cachePort.evictAll(CACHE_PIZZAS);
        }
        return restored;
    }

    @Override
    public boolean existsByName(String name) {
        return transactionPort.executeReadOnly(() -> pizzaRepository.existsByName(name));
    }
}
