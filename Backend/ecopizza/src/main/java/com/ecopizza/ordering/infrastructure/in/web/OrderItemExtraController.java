package com.ecopizza.ordering.infrastructure.in.web;

import com.ecopizza.ordering.application.dto.OrderItemExtraDTO;
import com.ecopizza.ordering.application.port.in.OrderItemExtraManagementUseCase;
import com.ecopizza.ordering.application.port.in.OrderItemManagementUseCase;
import com.ecopizza.ordering.application.port.in.OrderManagementUseCase;
import com.ecopizza.ordering.domain.model.Order;
import com.ecopizza.ordering.domain.model.OrderItem;
import com.ecopizza.ordering.domain.model.OrderItemExtra;
import com.ecopizza.shared.api.ApiResponse;
import com.ecopizza.shared.security.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/order-item-extras")
public class OrderItemExtraController {

    private final OrderItemExtraManagementUseCase orderItemExtraManagementUseCase;
    private final OrderItemManagementUseCase orderItemManagementUseCase;
    private final OrderManagementUseCase orderManagementUseCase;
    private final SecurityUtils securityUtils;

    public OrderItemExtraController(OrderItemExtraManagementUseCase orderItemExtraManagementUseCase,
                                    OrderItemManagementUseCase orderItemManagementUseCase,
                                    OrderManagementUseCase orderManagementUseCase,
                                    SecurityUtils securityUtils) {
        this.orderItemExtraManagementUseCase = orderItemExtraManagementUseCase;
        this.orderItemManagementUseCase = orderItemManagementUseCase;
        this.orderManagementUseCase = orderManagementUseCase;
        this.securityUtils = securityUtils;
    }

    private void validarAccesoAOrderItem(Integer orderItemId) {
        if (!securityUtils.isAdmin()) {
            Integer currentUserId = securityUtils.getCurrentUserId();
            if (currentUserId == null) {
                throw new AccessDeniedException("Usuario no autenticado");
            }

            OrderItem orderItem = orderItemManagementUseCase.obtenerPorId(orderItemId)
                    .orElseThrow(() -> new IllegalArgumentException("El \u00edtem de pedido no existe"));

            Order order = orderManagementUseCase.obtenerPorId(orderItem.getOrderId())
                    .orElseThrow(() -> new IllegalArgumentException("El pedido no existe"));

            if (!order.belongsTo(currentUserId)) {
                throw new AccessDeniedException("No tienes permiso para acceder a este \u00edtem");
            }
        }
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<OrderItemExtraDTO>>> listarTodos() {
        if (!securityUtils.isAdmin()) {
            throw new AccessDeniedException("Solo administradores pueden listar todos los extras");
        }

        List<OrderItemExtra> extras = orderItemExtraManagementUseCase.listarTodos();
        List<OrderItemExtraDTO> extrasDTO = extras.stream()
                .map(OrderItemExtraDTO::new)
                .toList();
        return ResponseEntity.ok(ApiResponse.success(extrasDTO));
    }

    @GetMapping("/order-item/{orderItemId}")
    public ResponseEntity<Object> obtenerPorOrderItemId(@PathVariable("orderItemId") Integer orderItemId) {
        try {
            validarAccesoAOrderItem(orderItemId);
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ApiResponse.error(e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(e.getMessage()));
        }

        List<OrderItemExtra> extras = orderItemExtraManagementUseCase.obtenerPorOrderItemId(orderItemId);
        List<OrderItemExtraDTO> extrasDTO = extras.stream()
                .map(OrderItemExtraDTO::new)
                .toList();
        return ResponseEntity.ok(ApiResponse.success(extrasDTO));
    }

    @PostMapping
    public ResponseEntity<Object> crear(@Valid @RequestBody OrderItemExtraDTO orderItemExtraDTO) {
        try {
            validarAccesoAOrderItem(orderItemExtraDTO.getOrderItemId());

            OrderItemExtra orderItemExtra = new OrderItemExtra();
            orderItemExtra.setOrderItemId(orderItemExtraDTO.getOrderItemId());
            orderItemExtra.setIngredientId(orderItemExtraDTO.getIngredientId());
            orderItemExtra.setIngredientName(orderItemExtraDTO.getIngredientName());
            orderItemExtra.setExtraCost(orderItemExtraDTO.getExtraCost());

            OrderItemExtra creado = orderItemExtraManagementUseCase.crearOrderItemExtra(orderItemExtra);
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ApiResponse.success(new OrderItemExtraDTO(creado), "Creado exitosamente"));
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ApiResponse.error(e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(e.getMessage()));
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @DeleteMapping("/order-item/{orderItemId}")
    public ResponseEntity<Object> eliminarPorOrderItemId(@PathVariable("orderItemId") Integer orderItemId) {
        try {
            validarAccesoAOrderItem(orderItemId);

            orderItemExtraManagementUseCase.eliminarPorOrderItemId(orderItemId);
            return ResponseEntity.noContent().build();
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ApiResponse.error(e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(e.getMessage()));
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Object> eliminar(@PathVariable("id") Integer id) {
        try {
            Optional<OrderItemExtra> extraOpt = orderItemExtraManagementUseCase.obtenerPorId(id);
            if (extraOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
            }
            validarAccesoAOrderItem(extraOpt.get().getOrderItemId());

            orderItemExtraManagementUseCase.eliminar(id);
            return ResponseEntity.noContent().build();
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ApiResponse.error(e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(e.getMessage()));
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }
}
