package com.ecopizza.catalog.infrastructure.in.web;

import com.ecopizza.catalog.application.dto.PromotionDTO;
import com.ecopizza.catalog.application.port.in.PromotionManagementUseCase;
import com.ecopizza.catalog.domain.model.Promotion;
import com.ecopizza.shared.api.ApiResponse;
import com.ecopizza.shared.api.PageResponseDTO;
import com.ecopizza.shared.domain.valueobject.PageQuery;
import com.ecopizza.shared.domain.valueobject.PageResult;
import com.ecopizza.shared.security.SecurityUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/promociones")
public class PromotionController {

    private static final String MSG_KEY = "message";

    private final PromotionManagementUseCase promotionUseCase;
    private final SecurityUtils securityUtils;

    public PromotionController(PromotionManagementUseCase promotionUseCase, SecurityUtils securityUtils) {
        this.promotionUseCase = promotionUseCase;
        this.securityUtils = securityUtils;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<?>> listarTodas(
            @RequestParam(value = "includeDeleted", defaultValue = "false") boolean includeDeleted,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {

        if (page != null && size != null) {
            int pageIndex = Math.max(0, page > 0 ? page - 1 : page);
            int pageSize = Math.max(1, size);
            PageResult<Promotion> promoPage = promotionUseCase.listarPromocionesPaginadas(includeDeleted, PageQuery.of(pageIndex, pageSize));
            List<PromotionDTO> dtos = promoPage.content().stream().map(PromotionDTO::new).toList();
            PageResponseDTO<PromotionDTO> pageResponse = PageResponseDTO.from(promoPage, dtos);
            return ResponseEntity.ok(ApiResponse.success(pageResponse));
        }

        List<Promotion> promotions = promotionUseCase.listarPromociones(includeDeleted);
        List<PromotionDTO> dtos = promotions.stream()
            .map(PromotionDTO::new)
            .toList();
        return ResponseEntity.ok(ApiResponse.success(dtos));
    }

    @GetMapping("/activas")
    public ResponseEntity<ApiResponse<?>> listarActivas(
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {

        if (page != null && size != null) {
            int pageIndex = Math.max(0, page > 0 ? page - 1 : page);
            int pageSize = Math.max(1, size);
            PageResult<Promotion> promoPage = promotionUseCase.listarActivasPaginadas(PageQuery.of(pageIndex, pageSize));
            List<PromotionDTO> dtos = promoPage.content().stream().map(PromotionDTO::new).toList();
            PageResponseDTO<PromotionDTO> pageResponse = PageResponseDTO.from(promoPage, dtos);
            return ResponseEntity.ok(ApiResponse.success(pageResponse));
        }

        List<Promotion> promotions = promotionUseCase.listarPromocionesActivas();
        List<PromotionDTO> dtos = promotions.stream()
            .map(PromotionDTO::new)
            .toList();
        return ResponseEntity.ok(ApiResponse.success(dtos));
    }

    @GetMapping("/activas/{tipo}")
    public ResponseEntity<ApiResponse<List<PromotionDTO>>> listarActivasPorTipo(@PathVariable("tipo") Promotion.ApplicableTo tipo) {
        List<Promotion> promotions = promotionUseCase.listarPromocionesActivasPorTipo(tipo);
        List<PromotionDTO> dtos = promotions.stream()
            .map(PromotionDTO::new)
            .toList();
        return ResponseEntity.ok(ApiResponse.success(dtos));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<PromotionDTO>> obtenerPorId(@PathVariable("id") Integer id) {
        Optional<Promotion> promotion = promotionUseCase.obtenerPorId(id);
        return promotion.map(p -> ResponseEntity.ok(ApiResponse.success(new PromotionDTO(p))))
            .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/codigo/{code}")
    public ResponseEntity<ApiResponse<PromotionDTO>> obtenerPorCodigo(@PathVariable("code") String code) {
        Optional<Promotion> promotion = promotionUseCase.obtenerPorCodigo(code);
        return promotion.map(p -> ResponseEntity.ok(ApiResponse.success(new PromotionDTO(p))))
            .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/validar")
    public ResponseEntity<Object> validarPromocion(@RequestBody Map<String, Object> request) {
        try {
            Object rawCode = request.get("code");
            Object rawTotal = request.get("orderTotal");
            if (rawCode == null || rawCode.toString().isBlank() || rawTotal == null) {
                return ResponseEntity.badRequest().body(Map.of(
                    "valid", false,
                    MSG_KEY, "Debe proporcionar el código de promoción y el monto total del pedido."
                ));
            }
            String code = rawCode.toString();
            BigDecimal orderTotal = new BigDecimal(rawTotal.toString());

            Object rawUserId = request.get("userId");
            Integer userId = rawUserId != null ? Integer.parseInt(rawUserId.toString()) : null;

            // PREVENCIÓN DE IDOR: Forzar que el usuario solo pueda validar para sí mismo
            if (!securityUtils.isAdmin()) {
                Integer currentUserId = securityUtils.getCurrentUserId();
                if (currentUserId == null) {
                    throw new AccessDeniedException("Usuario no autenticado");
                }
                userId = currentUserId;
            }

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> items =
                (List<Map<String, Object>>) request.get("items");

            if (items != null && !items.isEmpty()) {
                Map<String, Object> result = promotionUseCase.validarPromocionConItems(
                    code, orderTotal, userId, items
                );
                return ResponseEntity.ok(ApiResponse.success(result));
            } else if (userId != null) {
                Map<String, Object> result = promotionUseCase.validarPromocionParaUsuario(code, orderTotal, userId);
                return ResponseEntity.ok(ApiResponse.success(result));
            } else {
                BigDecimal discount = promotionUseCase.calcularDescuento(code, orderTotal);
                return ResponseEntity.ok(ApiResponse.success(Map.of(
                    "valid", true,
                    "discount", discount,
                    "finalTotal", orderTotal.subtract(discount))
                ));
            }
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of(
                "valid", false,
                MSG_KEY, e.getMessage() != null ? e.getMessage() : "Promoción inválida"
            ));
        }
    }

    @PostMapping
    public ResponseEntity<Object> crear(@RequestBody PromotionDTO promotionDTO) {
        try {
            Promotion promotion = mapFromDto(promotionDTO);
            Promotion nuevaPromocion = promotionUseCase.crearPromocion(promotion);
            return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(new PromotionDTO(nuevaPromocion), "Creado exitosamente"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage() != null ? e.getMessage() : "Datos de promoción inválidos"));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<Object> actualizar(@PathVariable("id") Integer id, @RequestBody PromotionDTO promotionDTO) {
        try {
            Promotion promotion = mapFromDto(promotionDTO);
            Promotion promocionActualizada = promotionUseCase.actualizarPromocion(id, promotion);
            return ResponseEntity.ok(ApiResponse.success(new PromotionDTO(promocionActualizada)));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage() != null ? e.getMessage() : "Datos de promoción inválidos"));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Object> eliminar(@PathVariable("id") Integer id) {
        try {
            promotionUseCase.eliminarPromocion(id);
            return ResponseEntity.ok().body(Map.of(MSG_KEY, "Promoción eliminada lógicamente", "id", id));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage() != null ? e.getMessage() : "No se pudo eliminar la promoción"));
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error("Error al eliminar promoción: " + e.getMessage()));
        }
    }

    @PatchMapping("/{id}/restore")
    public ResponseEntity<Object> restorePromotion(@PathVariable("id") Integer id) {
        boolean restaurado = promotionUseCase.restaurarPromocion(id);
        if (restaurado) {
            return ResponseEntity.ok(ApiResponse.success(Map.of(MSG_KEY, "Promoción restaurada con éxito", "id", id)));
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.error("Promoción no encontrada"));
    }

    @PatchMapping("/{id}/activar")
    public ResponseEntity<Object> activar(@PathVariable("id") Integer id) {
        try {
            Promotion promocionActualizada = promotionUseCase.activarPromocion(id);
            return ResponseEntity.ok(ApiResponse.success(new PromotionDTO(promocionActualizada)));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage() != null ? e.getMessage() : "No se pudo activar la promoción"));
        }
    }

    @PatchMapping("/{id}/desactivar")
    public ResponseEntity<Object> desactivar(@PathVariable("id") Integer id) {
        try {
            Promotion promocionActualizada = promotionUseCase.desactivarPromocion(id);
            return ResponseEntity.ok(ApiResponse.success(new PromotionDTO(promocionActualizada)));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage() != null ? e.getMessage() : "No se pudo desactivar la promoción"));
        }
    }

    @GetMapping("/proximas-vencer")
    public ResponseEntity<ApiResponse<List<PromotionDTO>>> proximasAVencer(@RequestParam(value = "dias", defaultValue = "7") int dias) {
        List<Promotion> promotions = promotionUseCase.obtenerPromocionesProximasAVencer(dias);
        List<PromotionDTO> dtos = promotions.stream()
            .map(PromotionDTO::new)
            .toList();
        return ResponseEntity.ok(ApiResponse.success(dtos));
    }

    private Promotion mapFromDto(PromotionDTO promotionDTO) {
        Promotion promotion = new Promotion();
        promotion.setCode(promotionDTO.getCode());
        promotion.setName(promotionDTO.getName());
        promotion.setDescription(promotionDTO.getDescription());
        if (promotionDTO.getDiscountType() != null) {
            promotion.setDiscountType(Promotion.DiscountType.valueOf(promotionDTO.getDiscountType()));
        }
        promotion.setDiscountValue(promotionDTO.getDiscountValue());
        promotion.setFinalPrice(promotionDTO.getFinalPrice());
        promotion.setMinPurchase(promotionDTO.getMinPurchase());
        promotion.setMaxDiscount(promotionDTO.getMaxDiscount());
        if (promotionDTO.getIsActive() != null) promotion.setIsActive(promotionDTO.getIsActive());
        promotion.setStartDate(promotionDTO.getStartDate());
        promotion.setEndDate(promotionDTO.getEndDate());
        promotion.setUsageLimit(promotionDTO.getUsageLimit());
        if (promotionDTO.getApplicableTo() != null) {
            promotion.setApplicableTo(Promotion.ApplicableTo.valueOf(promotionDTO.getApplicableTo()));
        }
        return promotion;
    }
}
