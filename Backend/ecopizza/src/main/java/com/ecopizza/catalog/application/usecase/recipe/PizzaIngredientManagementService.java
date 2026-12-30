package com.ecopizza.catalog.application.usecase.recipe;

import com.ecopizza.catalog.application.port.in.PizzaIngredientManagementUseCase;
import com.ecopizza.catalog.domain.model.PizzaIngredient;
import com.ecopizza.catalog.domain.model.PizzaIngredientId;
import com.ecopizza.catalog.domain.port.out.PizzaIngredientRepositoryPort;
import com.ecopizza.shared.domain.port.out.CachePort;
import com.ecopizza.shared.domain.port.out.TransactionPort;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public class PizzaIngredientManagementService implements PizzaIngredientManagementUseCase {

    private static final String CACHE_PIZZAS = "pizzas";

    private final PizzaIngredientRepositoryPort pizzaIngredientRepository;
    private final TransactionPort transactionPort;
    private final CachePort cachePort;

    public PizzaIngredientManagementService(PizzaIngredientRepositoryPort pizzaIngredientRepository,
                                            TransactionPort transactionPort,
                                            CachePort cachePort) {
        this.pizzaIngredientRepository = pizzaIngredientRepository;
        this.transactionPort = transactionPort;
        this.cachePort = cachePort;
    }

    @Override
    public List<PizzaIngredient> listarPizzaIngredientes() {
        return transactionPort.executeReadOnly(pizzaIngredientRepository::findAll);
    }

    @Override
    public Optional<PizzaIngredient> obtenerPorId(PizzaIngredientId id) {
        return transactionPort.executeReadOnly(() -> pizzaIngredientRepository.findById(id));
    }

    @Override
    public PizzaIngredient crearPizzaIngrediente(PizzaIngredient pizzaIngredient) {
        PizzaIngredient saved = transactionPort.executeInTransaction(() -> {
            pizzaIngredient.ensurePositiveQuantity();
            return pizzaIngredientRepository.save(pizzaIngredient);
        });
        cachePort.evictAll(CACHE_PIZZAS);
        return saved;
    }

    @Override
    public PizzaIngredient actualizarPizzaIngrediente(PizzaIngredientId id, PizzaIngredient pizzaIngredientActualizado) {
        PizzaIngredient saved = transactionPort.executeInTransaction(() -> {
            Optional<PizzaIngredient> piOpt = pizzaIngredientRepository.findById(id);
            if (piOpt.isEmpty()) {
                return null;
            }
            PizzaIngredient pi = piOpt.get();
            pi.setIsDefault(pizzaIngredientActualizado.getIsDefault());
            if (pizzaIngredientActualizado.getQuantity() != null
                    && pizzaIngredientActualizado.getQuantity().compareTo(BigDecimal.ZERO) > 0) {
                pi.setQuantity(pizzaIngredientActualizado.getQuantity());
            }
            if (pizzaIngredientActualizado.getCreatedAt() != null) {
                pi.setCreatedAt(pizzaIngredientActualizado.getCreatedAt());
            }
            return pizzaIngredientRepository.save(pi);
        });
        cachePort.evictAll(CACHE_PIZZAS);
        return saved;
    }

    @Override
    public boolean eliminarPizzaIngrediente(PizzaIngredientId id) {
        boolean deleted = transactionPort.executeInTransaction(() -> {
            if (!pizzaIngredientRepository.existsById(id)) {
                return false;
            }
            pizzaIngredientRepository.deleteById(id);
            return true;
        });
        if (deleted) {
            cachePort.evictAll(CACHE_PIZZAS);
        }
        return deleted;
    }

    @Override
    public void eliminarRecetaDePizza(Integer pizzaId) {
        transactionPort.executeInTransactionVoid(
                () -> pizzaIngredientRepository.deleteAllByPizzaIdAndFlush(pizzaId));
        cachePort.evictAll(CACHE_PIZZAS);
    }

    @Override
    public List<PizzaIngredient> listarPorPizzaId(Integer pizzaId) {
        return transactionPort.executeReadOnly(() -> pizzaIngredientRepository.findByPizzaId(pizzaId));
    }

    @Override
    public List<PizzaIngredient> listarPorIngredientId(Integer ingredientId) {
        return transactionPort.executeReadOnly(() -> pizzaIngredientRepository.findByIngredientId(ingredientId));
    }
}
