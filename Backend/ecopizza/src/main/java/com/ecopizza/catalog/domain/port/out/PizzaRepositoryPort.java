package com.ecopizza.catalog.domain.port.out;

import com.ecopizza.catalog.domain.model.Pizza;
import com.ecopizza.shared.domain.valueobject.PageQuery;
import com.ecopizza.shared.domain.valueobject.PageResult;

import java.util.List;
import java.util.Optional;

public interface PizzaRepositoryPort {

    List<Pizza> findAll();

    List<Pizza> findByDeletedAtIsNull();

    PageResult<Pizza> findAll(PageQuery query);

    PageResult<Pizza> findByDeletedAtIsNull(PageQuery query);

    Optional<Pizza> findById(Integer id);

    boolean existsByName(String name);

    boolean existsByCategoryIdAndDeletedAtIsNull(Integer categoryId);

    Pizza save(Pizza pizza);
}
