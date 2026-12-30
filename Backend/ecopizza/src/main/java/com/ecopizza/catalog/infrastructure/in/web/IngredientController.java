package com.ecopizza.catalog.infrastructure.in.web;

import com.ecopizza.catalog.application.dto.IngredientDTO;
import com.ecopizza.catalog.application.port.in.IngredientManagementUseCase;
import com.ecopizza.catalog.domain.model.Ingredient;

import org.springframework.http.ResponseEntity;
import com.ecopizza.shared.api.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/ingredients")
public class IngredientController {

    private static final String MSG_KEY = "message";
    private static final String MSG_NOT_FOUND = "Ingrediente no encontrado";

    private final IngredientManagementUseCase ingredientUseCase;

    public IngredientController(IngredientManagementUseCase ingredientUseCase) {
        this.ingredientUseCase = ingredientUseCase;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<IngredientDTO>>> listarIngredientes(@RequestParam(value = "includeDeleted", defaultValue = "false") boolean includeDeleted) {
        List<Ingredient> ingredientes = ingredientUseCase.listarIngredientes(includeDeleted);
        List<IngredientDTO> ingredientesDTO = ingredientes.stream()
                .map(IngredientDTO::new)
                .toList();
        return ResponseEntity.ok(ApiResponse.success(ingredientesDTO));
    }

    @GetMapping("/available")
    public ResponseEntity<ApiResponse<List<IngredientDTO>>> listarIngredientesDisponibles() {
        List<Ingredient> ingredientes = ingredientUseCase.listarIngredientes().stream()
                .filter(Ingredient::canBeOrderedAsExtra)
                .toList();
        List<IngredientDTO> ingredientesDTO = ingredientes.stream()
                .map(IngredientDTO::new)
                .toList();
        return ResponseEntity.ok(ApiResponse.success(ingredientesDTO));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Object> obtenerIngredientePorId(@PathVariable("id") Integer id) {
        Optional<Ingredient> ingredientOpt = ingredientUseCase.obtenerPorId(id);
        if (ingredientOpt.isPresent()) {
            IngredientDTO ingredientDTO = new IngredientDTO(ingredientOpt.get());
            return ResponseEntity.ok(ApiResponse.success(ingredientDTO));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(MSG_KEY, MSG_NOT_FOUND));
        }
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Object> crearIngrediente(@RequestBody IngredientDTO ingredientDTO) {
        if (ingredientUseCase.existsByName(ingredientDTO.getName())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of(MSG_KEY, "El nombre del ingrediente ya existe"));
        }

        Ingredient ingredient = mapFromDto(ingredientDTO);
        Ingredient nuevoIngrediente = ingredientUseCase.crearIngrediente(ingredient);
        IngredientDTO responseDTO = new IngredientDTO(nuevoIngrediente);
        return ResponseEntity.ok(ApiResponse.success(responseDTO));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Object> actualizarIngrediente(@PathVariable("id") Integer id,
            @RequestBody IngredientDTO ingredientDTO) {
        Optional<Ingredient> existingOpt = ingredientUseCase.obtenerPorId(id);
        if (existingOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(MSG_KEY, MSG_NOT_FOUND));
        }
        Ingredient existing = existingOpt.get();
        Ingredient ingredientActualizado = mapFromDtoWithFallback(ingredientDTO, existing);

        Ingredient ingredient = ingredientUseCase.actualizarIngrediente(id, ingredientActualizado);
        if (ingredient != null) {
            IngredientDTO responseDTO = new IngredientDTO(ingredient);
            return ResponseEntity.ok(ApiResponse.success(responseDTO));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(MSG_KEY, MSG_NOT_FOUND));
        }
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Object> eliminarIngrediente(@PathVariable("id") Integer id) {
        boolean eliminado = ingredientUseCase.eliminarIngrediente(id);
        if (eliminado) {
            return ResponseEntity.ok(ApiResponse.success(Map.of(MSG_KEY, "Ingrediente eliminado lógicamente")));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(MSG_KEY, MSG_NOT_FOUND));
        }
    }

    @PatchMapping("/{id}/restore")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Object> restoreIngredient(@PathVariable("id") Integer id) {
        boolean restaurado = ingredientUseCase.restaurarIngrediente(id);
        if (restaurado) {
            return ResponseEntity.ok(ApiResponse.success(Map.of(MSG_KEY, "Ingrediente restaurado con éxito")));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(MSG_KEY, MSG_NOT_FOUND));
        }
    }

    @PatchMapping("/{id}/availability")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Object> cambiarDisponibilidad(
            @PathVariable("id") Integer id,
            @RequestParam("available") boolean available) {
        Optional<Ingredient> ingredientOpt = ingredientUseCase.obtenerPorId(id);
        if (ingredientOpt.isPresent()) {
            Ingredient ingredient = ingredientOpt.get();
            ingredient.setAvailable(available);
            Ingredient actualizado = ingredientUseCase.actualizarIngrediente(id, ingredient);
            IngredientDTO responseDTO = new IngredientDTO(actualizado);
            return ResponseEntity.ok(ApiResponse.success(responseDTO));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(MSG_KEY, MSG_NOT_FOUND));
        }
    }

    private Ingredient mapFromDto(IngredientDTO dto) {
        Ingredient ingredient = new Ingredient();
        ingredient.setName(dto.getName());
        ingredient.setExtraCost(dto.getExtraCost() != null ? dto.getExtraCost() : BigDecimal.ZERO);
        ingredient.setAvailable(dto.getIsAvailable());
        ingredient.setUnit(dto.getUnit() != null && !dto.getUnit().isBlank() ? dto.getUnit().trim() : "g");
        ingredient.setStockQuantity(dto.getStockQuantity() != null ? dto.getStockQuantity() : BigDecimal.ZERO);
        ingredient.setMinStock(dto.getMinStock() != null ? dto.getMinStock() : BigDecimal.ZERO);
        ingredient.setUnitCost(dto.getUnitCost() != null ? dto.getUnitCost() : BigDecimal.ZERO);
        ingredient.setExtraPortionQuantity(dto.getExtraPortionQuantity() != null ? dto.getExtraPortionQuantity() : new BigDecimal("50.00"));
        ingredient.setAllowAsExtra(dto.getAllowAsExtra() != null ? dto.getAllowAsExtra() : true);
        return ingredient;
    }

    private Ingredient mapFromDtoWithFallback(IngredientDTO dto, Ingredient existing) {
        Ingredient ingredient = new Ingredient();
        ingredient.setName(dto.getName() != null ? dto.getName() : existing.getName());
        ingredient.setExtraCost(dto.getExtraCost() != null ? dto.getExtraCost() : existing.getExtraCost());
        ingredient.setAvailable(dto.getIsAvailable());
        ingredient.setUnit(dto.getUnit() != null && !dto.getUnit().isBlank() ? dto.getUnit().trim() : existing.getUnit());
        ingredient.setStockQuantity(dto.getStockQuantity() != null ? dto.getStockQuantity() : existing.getStockQuantity());
        ingredient.setMinStock(dto.getMinStock() != null ? dto.getMinStock() : existing.getMinStock());
        ingredient.setUnitCost(dto.getUnitCost() != null ? dto.getUnitCost() : existing.getUnitCost());
        ingredient.setExtraPortionQuantity(dto.getExtraPortionQuantity() != null ? dto.getExtraPortionQuantity() : existing.getExtraPortionQuantity());
        ingredient.setAllowAsExtra(dto.getAllowAsExtra() != null ? dto.getAllowAsExtra() : existing.isAllowAsExtra());
        return ingredient;
    }
}
