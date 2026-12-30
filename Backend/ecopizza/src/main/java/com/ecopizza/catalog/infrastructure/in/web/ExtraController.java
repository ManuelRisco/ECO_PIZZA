package com.ecopizza.catalog.infrastructure.in.web;

import com.ecopizza.catalog.application.dto.ExtraDTO;
import com.ecopizza.catalog.application.port.in.ExtraManagementUseCase;
import com.ecopizza.catalog.domain.model.Extra;
import com.ecopizza.shared.api.ApiResponse;
import com.ecopizza.shared.api.PageResponseDTO;
import com.ecopizza.shared.domain.valueobject.PageQuery;
import com.ecopizza.shared.domain.valueobject.PageResult;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/extras")
public class ExtraController {

    private final ExtraManagementUseCase extraUseCase;

    public ExtraController(ExtraManagementUseCase extraUseCase) {
        this.extraUseCase = extraUseCase;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<?>> listarTodos(
            @RequestParam(value = "includeDeleted", defaultValue = "false") boolean includeDeleted,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {

        if (page != null && size != null) {
            int pageIndex = Math.max(0, page > 0 ? page - 1 : page);
            int pageSize = Math.max(1, size);
            PageResult<Extra> extraPage = extraUseCase.listarExtrasPaginados(includeDeleted, PageQuery.of(pageIndex, pageSize));
            List<ExtraDTO> dtos = extraPage.content().stream().map(ExtraDTO::new).toList();
            PageResponseDTO<ExtraDTO> pageResponse = PageResponseDTO.from(extraPage, dtos);
            return ResponseEntity.ok(ApiResponse.success(pageResponse));
        }

        List<Extra> extras = extraUseCase.listarExtras(includeDeleted);
        List<ExtraDTO> dtos = extras.stream()
            .map(ExtraDTO::new)
            .toList();
        return ResponseEntity.ok(ApiResponse.success(dtos));
    }

    @GetMapping("/disponibles")
    public ResponseEntity<ApiResponse<?>> listarDisponibles(
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {

        if (page != null && size != null) {
            int pageIndex = Math.max(0, page > 0 ? page - 1 : page);
            int pageSize = Math.max(1, size);
            PageResult<Extra> extraPage = extraUseCase.listarExtrasDisponiblesPaginados(PageQuery.of(pageIndex, pageSize));
            List<ExtraDTO> dtos = extraPage.content().stream().map(ExtraDTO::new).toList();
            PageResponseDTO<ExtraDTO> pageResponse = PageResponseDTO.from(extraPage, dtos);
            return ResponseEntity.ok(ApiResponse.success(pageResponse));
        }

        List<Extra> extras = extraUseCase.listarExtrasDisponibles();
        List<ExtraDTO> dtos = extras.stream()
            .map(ExtraDTO::new)
            .toList();
        return ResponseEntity.ok(ApiResponse.success(dtos));
    }

    @GetMapping("/categoria/{categoria}")
    public ResponseEntity<ApiResponse<List<ExtraDTO>>> listarPorCategoria(@PathVariable("categoria") Extra.ExtraCategory categoria) {
        List<Extra> extras = extraUseCase.listarExtrasPorCategoria(categoria);
        List<ExtraDTO> dtos = extras.stream()
            .map(ExtraDTO::new)
            .toList();
        return ResponseEntity.ok(ApiResponse.success(dtos));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ExtraDTO>> obtenerPorId(@PathVariable("id") Integer id) {
        Optional<Extra> extra = extraUseCase.obtenerPorId(id);
        return extra.map(e -> ResponseEntity.ok(ApiResponse.success(new ExtraDTO(e))))
            .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/buscar")
    public ResponseEntity<ApiResponse<List<ExtraDTO>>> buscarPorNombre(@RequestParam("nombre") String nombre) {
        List<Extra> extras = extraUseCase.buscarPorNombre(nombre);
        List<ExtraDTO> dtos = extras.stream()
            .map(ExtraDTO::new)
            .toList();
        return ResponseEntity.ok(ApiResponse.success(dtos));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Object> crear(@RequestBody ExtraDTO extraDTO) {
        try {
            Extra extra = mapFromDto(extraDTO);
            Extra nuevoExtra = extraUseCase.crearExtra(extra);
            return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(new ExtraDTO(nuevoExtra), "Creado exitosamente"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage() != null ? e.getMessage() : "Datos de extra inválidos"));
        }
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Object> actualizar(@PathVariable("id") Integer id, @RequestBody ExtraDTO extraDTO) {
        try {
            Extra extra = mapFromDto(extraDTO);
            Extra extraActualizado = extraUseCase.actualizarExtra(id, extra);
            return ResponseEntity.ok(ApiResponse.success(new ExtraDTO(extraActualizado)));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage() != null ? e.getMessage() : "Datos de extra inválidos"));
        }
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Object> eliminar(@PathVariable("id") Integer id) {
        try {
            extraUseCase.eliminarExtra(id);
            return ResponseEntity.ok().body(Map.of("message", "Extra eliminado lógicamente", "id", id));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage() != null ? e.getMessage() : "Datos de extra inválidos"));
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error("Error al eliminar extra: " + e.getMessage()));
        }
    }

    @PatchMapping("/{id}/disponibilidad")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Object> cambiarDisponibilidad(@PathVariable("id") Integer id) {
        try {
            Extra extraActualizado = extraUseCase.cambiarDisponibilidad(id);
            return ResponseEntity.ok(ApiResponse.success(new ExtraDTO(extraActualizado)));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage() != null ? e.getMessage() : "Datos de extra inválidos"));
        }
    }

    
    @PatchMapping("/{id}/restore")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Object> restaurarExtra(@PathVariable("id") Integer id) {
        boolean restaurado = extraUseCase.restaurarExtra(id);
        if (restaurado) {
            return ResponseEntity.ok(ApiResponse.success(Map.of("message", "Extra restaurado con éxito")));
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.error("Extra no encontrado"));
    }

    private Extra mapFromDto(ExtraDTO extraDTO) {
        Extra extra = new Extra();
        extra.setName(extraDTO.getName());
        extra.setDescription(extraDTO.getDescription());
        extra.setImageUrl(extraDTO.getImageUrl());
        extra.setPrice(extraDTO.getPrice());
        if (extraDTO.getCategory() != null) {
            extra.setCategory(Extra.ExtraCategory.valueOf(extraDTO.getCategory()));
        }
        extra.setIsAvailable(extraDTO.getIsAvailable() != null ? extraDTO.getIsAvailable() : true);
        extra.setDisplayOrder(extraDTO.getDisplayOrder() != null ? extraDTO.getDisplayOrder() : 0);
        extra.setStockQuantity(extraDTO.getStockQuantity() != null ? extraDTO.getStockQuantity() : 0);
        extra.setMinStock(extraDTO.getMinStock() != null ? extraDTO.getMinStock() : 5);
        extra.setUnitCost(extraDTO.getUnitCost() != null ? extraDTO.getUnitCost() : BigDecimal.ZERO);
        return extra;
    }
}
