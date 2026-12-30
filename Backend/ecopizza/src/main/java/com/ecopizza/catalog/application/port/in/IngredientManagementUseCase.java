package com.ecopizza.catalog.application.port.in;

import com.ecopizza.catalog.domain.model.Ingredient;

import java.util.List;
import java.util.Optional;

public interface IngredientManagementUseCase {

    List<Ingredient> listarIngredientes();

    List<Ingredient> listarIngredientes(boolean includeDeleted);

    Optional<Ingredient> obtenerPorId(Integer id);

    Ingredient crearIngrediente(Ingredient ingredient);

    Ingredient actualizarIngrediente(Integer id, Ingredient ingredientActualizado);

    boolean eliminarIngrediente(Integer id);

    boolean restaurarIngrediente(Integer id);

    boolean existsByName(String name);
}
