package com.ecopizza.catalog.infrastructure.in.web;

import com.ecopizza.catalog.application.dto.PizzaCreateDTO;
import com.ecopizza.catalog.application.dto.PizzaDTO;
import com.ecopizza.catalog.application.dto.PizzaIngredientDTO;
import com.ecopizza.catalog.application.port.in.PizzaCatalogUseCase;
import com.ecopizza.shared.api.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/pizzas")
public class PizzaController {

    private final PizzaCatalogUseCase pizzaCatalogUseCase;

    public PizzaController(PizzaCatalogUseCase pizzaCatalogUseCase) {
        this.pizzaCatalogUseCase = pizzaCatalogUseCase;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<?>> getAllPizzas(
            @RequestParam(value = "includeDeleted", defaultValue = "false") boolean includeDeleted,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {
        if (page != null && size != null) {
            return ResponseEntity.ok(ApiResponse.success(
                    pizzaCatalogUseCase.getAllPizzasPaged(includeDeleted, page, size)));
        }
        return ResponseEntity.ok(ApiResponse.success(
                pizzaCatalogUseCase.getAllPizzas(includeDeleted)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<PizzaDTO>> getPizzaById(@PathVariable("id") Integer id) {
        return ResponseEntity.ok(ApiResponse.success(pizzaCatalogUseCase.getPizzaById(id)));
    }

    @GetMapping("/{id}/recipe")
    public ResponseEntity<ApiResponse<List<PizzaIngredientDTO>>> getPizzaRecipe(@PathVariable("id") Integer id) {
        return ResponseEntity.ok(ApiResponse.success(pizzaCatalogUseCase.getPizzaRecipe(id)));
    }

    @PutMapping("/{id}/recipe")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PizzaDTO>> updatePizzaRecipe(
            @PathVariable("id") Integer id,
            @RequestBody List<PizzaIngredientDTO> recipeItems) {
        return ResponseEntity.ok(ApiResponse.success(
                pizzaCatalogUseCase.updatePizzaRecipe(id, recipeItems),
                "Receta de la pizza actualizada con \u00e9xito"));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PizzaDTO>> createPizza(@RequestBody PizzaCreateDTO pizzaDTO) {
        return new ResponseEntity<>(
                ApiResponse.success(pizzaCatalogUseCase.createPizza(pizzaDTO), "Pizza creada con \u00e9xito"),
                HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PizzaDTO>> updatePizza(
            @PathVariable("id") Integer id,
            @RequestBody PizzaCreateDTO pizzaDTO) {
        return ResponseEntity.ok(ApiResponse.success(
                pizzaCatalogUseCase.updatePizza(id, pizzaDTO),
                "Pizza actualizada con \u00e9xito"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deletePizza(@PathVariable("id") Integer id) {
        pizzaCatalogUseCase.deletePizza(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Pizza eliminada l\u00f3gicamente"));
    }

    @PatchMapping("/{id}/restore")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> restorePizza(@PathVariable("id") Integer id) {
        pizzaCatalogUseCase.restorePizza(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Pizza restaurada con \u00e9xito"));
    }
}
