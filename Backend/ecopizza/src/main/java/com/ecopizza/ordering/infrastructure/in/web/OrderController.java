package com.ecopizza.ordering.infrastructure.in.web;

import com.ecopizza.ordering.application.dto.CheckoutRequestDTO;
import com.ecopizza.ordering.application.dto.OrderCompleteDTO;
import com.ecopizza.ordering.application.dto.OrderDTO;
import com.ecopizza.ordering.application.port.in.ChangeOrderStatusUseCase;
import com.ecopizza.ordering.application.port.in.CreateDirectOrderUseCase;
import com.ecopizza.ordering.application.port.in.OrderManagementUseCase;
import com.ecopizza.ordering.application.port.in.OrderQueryUseCase;
import com.ecopizza.ordering.domain.model.Order;
import com.ecopizza.shared.api.ApiResponse;
import com.ecopizza.shared.exception.BadRequestException;
import com.ecopizza.shared.exception.InsufficientStockException;
import com.ecopizza.shared.exception.ResourceNotFoundException;
import com.ecopizza.shared.security.SecurityUtils;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private static final Logger logger = LoggerFactory.getLogger(OrderController.class);
    private static final String MSG_KEY = "message";
    private static final String STATUS_KEY = "status";

    private final OrderManagementUseCase orderManagementUseCase;
    private final CreateDirectOrderUseCase createDirectOrderUseCase;
    private final ChangeOrderStatusUseCase changeOrderStatusUseCase;
    private final OrderQueryUseCase orderQueryUseCase;
    private final SecurityUtils securityUtils;

    public OrderController(OrderManagementUseCase orderManagementUseCase,
                           CreateDirectOrderUseCase createDirectOrderUseCase,
                           ChangeOrderStatusUseCase changeOrderStatusUseCase,
                           OrderQueryUseCase orderQueryUseCase,
                           SecurityUtils securityUtils) {
        this.orderManagementUseCase = orderManagementUseCase;
        this.createDirectOrderUseCase = createDirectOrderUseCase;
        this.changeOrderStatusUseCase = changeOrderStatusUseCase;
        this.orderQueryUseCase = orderQueryUseCase;
        this.securityUtils = securityUtils;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<OrderDTO>>> listarOrders() {
        List<Order> orders;

        if (securityUtils.isAdmin()) {
            orders = orderManagementUseCase.listarOrders();
        } else {
            Integer userId = securityUtils.getCurrentUserId();
            if (userId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            }
            orders = orderManagementUseCase.obtenerPorUserId(userId);
        }

        List<OrderDTO> ordersDTO = orders.stream()
            .map(OrderDTO::new)
            .toList();
        return ResponseEntity.ok(ApiResponse.success(ordersDTO));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Object> obtenerOrderPorId(@PathVariable("id") Integer id) {
        Optional<Order> orderOpt = orderManagementUseCase.obtenerPorId(id);

        if (orderOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of(MSG_KEY, "Order no encontrado"));
        }

        Order order = orderOpt.get();

        if (!securityUtils.isAdmin()) {
            Integer currentUserId = securityUtils.getCurrentUserId();
            if (currentUserId == null || !order.getUserId().equals(currentUserId)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of(MSG_KEY, "No tienes permiso para ver este pedido"));
            }
        }

        OrderDTO orderDTO = new OrderDTO(order);
        return ResponseEntity.ok(ApiResponse.success(orderDTO));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<Object> obtenerOrdersPorUserId(@PathVariable("userId") Integer userId) {
        if (!securityUtils.isAdmin()) {
            Integer currentUserId = securityUtils.getCurrentUserId();
            if (currentUserId == null || !userId.equals(currentUserId)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of(MSG_KEY, "No tienes permiso para ver estos pedidos"));
            }
        }

        List<Order> orders = orderManagementUseCase.obtenerPorUserId(userId);
        List<OrderDTO> ordersDTO = orders.stream()
            .map(OrderDTO::new)
            .toList();
        return ResponseEntity.ok(ApiResponse.success(ordersDTO));
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<ApiResponse<List<OrderDTO>>> obtenerOrdersPorStatus(@PathVariable("status") String status) {
        if (!securityUtils.isAdmin()) {
            throw new AccessDeniedException("Solo administradores pueden listar pedidos por estado globalmente");
        }
        try {
            Order.OrderStatus orderStatus = Order.OrderStatus.valueOf(status.toUpperCase());
            List<Order> orders = orderManagementUseCase.obtenerPorStatus(orderStatus);
            List<OrderDTO> ordersDTO = orders.stream()
                .map(OrderDTO::new)
                .toList();
            return ResponseEntity.ok(ApiResponse.success(ordersDTO));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(null);
        }
    }

    @PostMapping
    public ResponseEntity<Object> crearOrder(@Valid @RequestBody OrderDTO orderDTO) {
        try {
            boolean isAdmin = securityUtils.isAdmin();
            Integer currentUserId = securityUtils.getCurrentUserId();
            if (!isAdmin && currentUserId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(MSG_KEY, "Usuario no autenticado"));
            }

            OrderDTO responseDto = createDirectOrderUseCase.createDirectOrder(orderDTO, currentUserId, isAdmin);
            return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(responseDto,
                        Boolean.TRUE.equals(responseDto.getEmailSent())
                                ? "Creado exitosamente y comprobante enviado por correo"
                                : "Creado exitosamente"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiResponse.error(e.getMessage()));
        }
    }

    @PostMapping("/checkout")
    public ResponseEntity<ApiResponse<OrderDTO>> checkout(@Valid @RequestBody CheckoutRequestDTO req) {
        try {
            Integer currentUserId = securityUtils.getCurrentUserId();
            if (!securityUtils.isAdmin()) {
                if (currentUserId == null) {
                    return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ApiResponse.error("Usuario no autenticado"));
                }
                if (req.getOrder() != null) {
                    req.getOrder().setUserId(currentUserId);
                }
            } else if (req.getOrder() != null && req.getOrder().getUserId() == null) {
                req.getOrder().setUserId(currentUserId);
            }

            OrderDTO responseDto = createDirectOrderUseCase.checkoutAndNotify(req);
            return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(responseDto,
                        Boolean.TRUE.equals(responseDto.getEmailSent())
                                ? "Pedido confirmado y comprobante enviado por correo"
                                : "Pedido procesado exitosamente"));
        } catch (InsufficientStockException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiResponse.error(e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<Object> actualizarOrder(@PathVariable("id") Integer id, @Valid @RequestBody OrderDTO orderDTO) {
        try {
            Order.DeliveryType deliveryType = Order.DeliveryType.DELIVERY;
            if (orderDTO.getDeliveryType() != null) {
                deliveryType = Order.DeliveryType.valueOf(orderDTO.getDeliveryType().toUpperCase());
            }

            Order order = new Order();
            order.setUserId(orderDTO.getUserId());
            order.setAddressId(orderDTO.getAddressId());
            order.setStatus(Order.OrderStatus.valueOf(orderDTO.getStatus()));
            order.setDeliveryType(deliveryType);
            order.setPaymentMethodId(orderDTO.getPaymentMethodId());
            order.setSubtotal(orderDTO.getSubtotal());
            order.setDeliveryFee(orderDTO.getDeliveryFee());
            order.setTotal(orderDTO.getTotal());
            order.setNotes(orderDTO.getNotes());
            order.setEstimatedDelivery(orderDTO.getEstimatedDelivery());

            Order orderActualizado = orderManagementUseCase.actualizarOrder(id, order);
            return ResponseEntity.ok(ApiResponse.success(new OrderDTO(orderActualizado)));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(MSG_KEY, e.getMessage()));
        }
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<Object> cambiarEstado(@PathVariable("id") Integer id, @RequestBody Map<String, String> payload) {
        String nuevoEstado = payload != null ? payload.get(STATUS_KEY) : null;
        if (nuevoEstado == null) {
            return ResponseEntity.badRequest().body(Map.of(MSG_KEY, "El campo 'status' es requerido"));
        }
        try {
            OrderDTO updatedDto = changeOrderStatusUseCase.changeOrderStatus(id, nuevoEstado, securityUtils.getCurrentUserId());
            return ResponseEntity.ok(ApiResponse.success(updatedDto));
        } catch (ResourceNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(MSG_KEY, "Pedido no encontrado"));
        } catch (BadRequestException e) {
            return ResponseEntity.badRequest().body(Map.of(MSG_KEY, e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of(MSG_KEY, "Estado inv\u00e1lido: " + nuevoEstado));
        } catch (Exception e) {
            logger.error("Error al cambiar estado del pedido #{}", id, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(MSG_KEY, "Error al actualizar el estado"));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Object> eliminarOrder(@PathVariable("id") Integer id) {
        try {
            orderManagementUseCase.eliminarOrder(id);
            return ResponseEntity.ok(ApiResponse.success(Map.of(MSG_KEY, "Order eliminado correctamente")));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(MSG_KEY, e.getMessage()));
        }
    }

    @GetMapping("/complete")
    public ResponseEntity<ApiResponse<List<OrderCompleteDTO>>> listarOrdersCompletos(
            @RequestParam(value = "limit", defaultValue = "1000") int limit) {
        Integer currentUserId = null;
        if (!securityUtils.isAdmin()) {
            currentUserId = securityUtils.getCurrentUserId();
            if (currentUserId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            }
        }
        List<OrderCompleteDTO> orders = orderQueryUseCase.listCompleteOrders(currentUserId, limit);
        return ResponseEntity.ok(ApiResponse.success(orders));
    }

    @GetMapping("/{id}/items")
    public ResponseEntity<ApiResponse<List<OrderCompleteDTO.OrderItemCompleteDTO>>> obtenerItemsCompletos(@PathVariable("id") Integer id) {
        Optional<Order> orderOpt = orderManagementUseCase.obtenerPorId(id);
        if (orderOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiResponse.error("Pedido no encontrado"));
        }

        if (!securityUtils.isAdmin()) {
            Integer currentUserId = securityUtils.getCurrentUserId();
            if (currentUserId == null || !orderOpt.get().getUserId().equals(currentUserId)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(ApiResponse.error("No tienes permiso para ver los \u00edtems de este pedido"));
            }
        }

        List<OrderCompleteDTO.OrderItemCompleteDTO> items = orderQueryUseCase.getCompleteOrderItems(id);
        return ResponseEntity.ok(ApiResponse.success(items));
    }
}
