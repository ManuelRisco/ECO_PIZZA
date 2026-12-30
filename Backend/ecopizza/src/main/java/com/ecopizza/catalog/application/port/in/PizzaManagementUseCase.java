package com.ecopizza.catalog.application.port.in;

import com.ecopizza.catalog.domain.model.Pizza;
import com.ecopizza.shared.domain.valueobject.PageQuery;
import com.ecopizza.shared.domain.valueobject.PageResult;

import java.util.List;
import java.util.Optional;

public interface PizzaManagementUseCase {

    List<Pizza> listarPizzas();

    List<Pizza> listarPizzas(boolean includeDeleted);

    PageResult<Pizza> listarPizzasPaginadas(boolean includeDeleted, PageQuery query);

    Optional<Pizza> obtenerPorId(Integer id);

    Pizza crearPizza(Pizza pizza);

    Pizza actualizarPizza(Integer id, Pizza pizzaActualizada);

    boolean eliminarPizza(Integer id);

    boolean restaurarPizza(Integer id);

    boolean existsByName(String name);
}
