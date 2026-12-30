package com.ecopizza.catalog.application.port.in;

import com.ecopizza.catalog.domain.model.Category;

import java.util.List;
import java.util.Optional;

public interface CategoryManagementUseCase {

    List<Category> listarCategorias();

    List<Category> listarTodasCategorias(boolean includeDeleted);

    Optional<Category> obtenerPorId(Integer id);

    Category crearCategoria(Category category);

    Category actualizarCategoria(Integer id, Category categoryActualizada);

    boolean eliminarCategoria(Integer id);

    boolean restaurarCategoria(Integer id);

    boolean existsByName(String name);
}
