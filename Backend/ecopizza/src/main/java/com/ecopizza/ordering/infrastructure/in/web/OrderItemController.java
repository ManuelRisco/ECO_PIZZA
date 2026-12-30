package com.ecopizza.ordering.infrastructure.in.web;

import com.ecopizza.ordering.application.dto.OrderItemDTO;
import com.ecopizza.ordering.application.port.in.OrderItemManagementUseCase;
import com.ecopizza.ordering.application.port.in.OrderManagementUseCase;
import com.ecopizza.ordering.domain.model.Order;
import com.ecopizza.ordering.domain.model.OrderItem;
import com.ecopizza.shared.api.ApiResponse;
import com.ecopizza.shared.security.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/order-items")
public class OrderItemController {

    private static final String MSG_KEY = "message";
    private static final String ERROR_NOT_FOUND = "OrderItem no encontrado";

    private final OrderItemManagementUseCase orderItemManagementUseCase;
    private final OrderManagementUseCase orderManagementUseCase;
    private final SecurityUtils securityUtils;

    public OrderItemController(OrderItemManagementUseCase orderItemManagementUseCase,
                               OrderManagementUseCase orderManagementUseCase,
                               SecurityUtils securityUtils) {
        this.orderItemManagementUseCase = orderItemManagementUseCase;
        this.orderManagementUseCase = orderManagementUseCase;
        this.securityUtils = securityUtils;
    }

    private void validarAccesoAOrder(Integer orderId) {
        if (!securityUtils.isAdmin()) {
            Integer currentUserId = securityUtils.getCurrentUserId();
            if (currentUserId == null) {
                throw new AccessDeniedException("Usuario no autenticado");
            }

            Order order = orderManagementUseCase.obtenerPorId(orderId)
                    .orElseThrow(() -> new IllegalArgumentException("El pedido no existe"));

            if (!order.belongsTo(currentUserId)) {
                throw new AccessDeniedException("No tienes permiso para acceder a este pedido");
            }
        }
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<OrderItemDTO>>> listarOrderItems() {
        if (!securityUtils.isAdmin()) {
            throw new AccessDeniedException("Solo administradores pueden listar todos los items");
        }

        List<OrderItem> orderItems = orderItemManagementUseCase.listarOrderItems();
        List<OrderItemDTO> orderItemsDTO = orderItems.stream()
                .map(OrderItemDTO::new)
                .toList();
        return ResponseEntity.ok(ApiResponse.success(orderItemsDTO));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Object> obtenerOrderItemPorId(@PathVariable("id") Integer id) {
        Optional<OrderItem> orderItemOpt = orderItemManagementUseCase.obtenerPorId(id);
        if (orderItemOpt.isPresent()) {
            OrderItem orderItem = orderItemOpt.get();
            try {
                validarAccesoAOrder(orderItem.getOrderId());
            } catch (AccessDeniedException e) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(Map.of(MSG_KEY, e.getMessage()));
            }

            return ResponseEntity.ok(ApiResponse.success(new OrderItemDTO(orderItem)));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of(MSG_KEY, ERROR_NOT_FOUND));
        }
    }

    @GetMapping("/order/{orderId}")
    public ResponseEntity<Object> obtenerOrderItemsPorOrderId(@PathVariable("orderId") Integer orderId) {
        try {
            validarAccesoAOrder(orderId);
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of(MSG_KEY, e.getMessage()));
        }

        List<OrderItem> orderItems = orderItemManagementUseCase.obtenerPorOrderId(orderId);
        List<OrderItemDTO> orderItemsDTO = orderItems.stream()
                .map(OrderItemDTO::new)
                .toList();
        return ResponseEntity.ok(ApiResponse.success(orderItemsDTO));
    }

    @PostMapping
    public ResponseEntity<Object> crearOrderItem(@Valid @RequestBody OrderItemDTO orderItemDTO) {
        try {
            validarAccesoAOrder(orderItemDTO.getOrderId());

            OrderItem orderItemCreado = orderItemManagementUseCase.crearOrderItemCalculado(orderItemDTO);
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ApiResponse.success(new OrderItemDTO(orderItemCreado), "Creado exitosamente"));
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of(MSG_KEY, e.getMessage()));
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of(MSG_KEY, e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<Object> actualizarOrderItem(@PathVariable("id") Integer id, @Valid @RequestBody OrderItemDTO orderItemDTO) {
        try {
            Optional<OrderItem> orderItemOpt = orderItemManagementUseCase.obtenerPorId(id);
            if (orderItemOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of(MSG_KEY, ERROR_NOT_FOUND));
            }
            validarAccesoAOrder(orderItemOpt.get().getOrderId());

            if (!orderItemOpt.get().getOrderId().equals(orderItemDTO.getOrderId())) {
                validarAccesoAOrder(orderItemDTO.getOrderId());
            }

            OrderItem orderItemActualizado = orderItemManagementUseCase.actualizarOrderItemCalculado(id, orderItemDTO);
            return ResponseEntity.ok(ApiResponse.success(new OrderItemDTO(orderItemActualizado)));
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of(MSG_KEY, e.getMessage()));
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of(MSG_KEY, e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Object> eliminarOrderItem(@PathVariable("id") Integer id) {
        try {
            Optional<OrderItem> orderItemOpt = orderItemManagementUseCase.obtenerPorId(id);
            if (orderItemOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of(MSG_KEY, ERROR_NOT_FOUND));
            }
            validarAccesoAOrder(orderItemOpt.get().getOrderId());

            orderItemManagementUseCase.eliminarOrderItem(id);
            return ResponseEntity.ok(ApiResponse.success(Map.of(MSG_KEY, "OrderItem eliminado correctamente")));
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of(MSG_KEY, e.getMessage()));
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of(MSG_KEY, e.getMessage()));
        }
    }
}
