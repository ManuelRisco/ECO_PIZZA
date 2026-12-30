package com.ecopizza.catalog.infrastructure.in.web;

import com.ecopizza.shared.api.ApiResponse;
import com.ecopizza.catalog.application.mapper.CategoryMapper;
import com.ecopizza.catalog.application.dto.CategoryDTO;
import com.ecopizza.catalog.application.port.in.CategoryManagementUseCase;
import com.ecopizza.catalog.domain.model.Category;
import com.ecopizza.shared.exception.BadRequestException;
import com.ecopizza.shared.exception.ResourceNotFoundException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private static final String MSG_NOT_FOUND_PREFIX = "Categoría no encontrada con id: ";

    private final CategoryManagementUseCase categoryUseCase;
    private final CategoryMapper categoryMapper;

    public CategoryController(CategoryManagementUseCase categoryUseCase, CategoryMapper categoryMapper) {
        this.categoryUseCase = categoryUseCase;
        this.categoryMapper = categoryMapper;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<CategoryDTO>>> getAllCategories(
            @RequestParam(value = "includeDeleted", defaultValue = "false") boolean includeDeleted) {
        List<Category> categorias = categoryUseCase.listarTodasCategorias(includeDeleted);
        return ResponseEntity.ok(ApiResponse.success(categoryMapper.toDtoList(categorias)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<CategoryDTO>> getCategoryById(@PathVariable("id") Integer id) {
        Category category = categoryUseCase.obtenerPorId(id)
            .orElseThrow(() -> new ResourceNotFoundException(MSG_NOT_FOUND_PREFIX + id));
        return ResponseEntity.ok(ApiResponse.success(categoryMapper.toDto(category)));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<CategoryDTO>> createCategory(@RequestBody CategoryDTO categoryDTO) {
        if (categoryUseCase.existsByName(categoryDTO.getName())) {
            throw new BadRequestException("El nombre de la categoría ya existe");
        }
        
        Category category = categoryMapper.toEntity(categoryDTO);
        Category nuevaCategoria = categoryUseCase.crearCategoria(category);
        return new ResponseEntity<>(ApiResponse.success(categoryMapper.toDto(nuevaCategoria), "Categoría creada con éxito"), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<CategoryDTO>> updateCategory(@PathVariable("id") Integer id, @RequestBody CategoryDTO categoryDTO) {
        Category categoryExistente = categoryUseCase.obtenerPorId(id)
            .orElseThrow(() -> new ResourceNotFoundException(MSG_NOT_FOUND_PREFIX + id));
            
        categoryMapper.updateEntityFromDto(categoryDTO, categoryExistente);
        Category categoryActualizada = categoryUseCase.actualizarCategoria(id, categoryExistente);
        
        return ResponseEntity.ok(ApiResponse.success(categoryMapper.toDto(categoryActualizada), "Categoría actualizada con éxito"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteCategory(@PathVariable("id") Integer id) {
        if (!categoryUseCase.eliminarCategoria(id)) {
            throw new ResourceNotFoundException(MSG_NOT_FOUND_PREFIX + id);
        }
        return ResponseEntity.ok(ApiResponse.success(null, "Categoría eliminada lógicamente"));
    }

    @PatchMapping("/{id}/restore")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> restoreCategory(@PathVariable("id") Integer id) {
        if (!categoryUseCase.restaurarCategoria(id)) {
            throw new ResourceNotFoundException(MSG_NOT_FOUND_PREFIX + id);
        }
        return ResponseEntity.ok(ApiResponse.success(null, "Categoría restaurada con éxito"));
    }
}
