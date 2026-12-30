package com.ecopizza.ordering.application.usecase.item;

import com.ecopizza.ordering.application.dto.OrderItemDTO;
import com.ecopizza.ordering.application.port.in.OrderItemManagementUseCase;
import com.ecopizza.ordering.application.port.out.OrderingCatalogPricingPort;
import com.ecopizza.ordering.domain.model.OrderItem;
import com.ecopizza.ordering.domain.port.out.OrderItemRepositoryPort;
import com.ecopizza.shared.domain.port.out.TransactionPort;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public class OrderItemManagementService implements OrderItemManagementUseCase {

    private static final String ITEM_TYPE_PIZZA = "PIZZA";

    private final OrderItemRepositoryPort orderItemRepositoryPort;
    private final OrderingCatalogPricingPort catalogPricingPort;
    private final TransactionPort transactionPort;

    public OrderItemManagementService(OrderItemRepositoryPort orderItemRepositoryPort,
                                      OrderingCatalogPricingPort catalogPricingPort,
                                      TransactionPort transactionPort) {
        this.orderItemRepositoryPort = orderItemRepositoryPort;
        this.catalogPricingPort = catalogPricingPort;
        this.transactionPort = transactionPort;
    }

    @Override
    public List<OrderItem> listarOrderItems() {
        return orderItemRepositoryPort.findAll();
    }

    @Override
    public Optional<OrderItem> obtenerPorId(Integer id) {
        return orderItemRepositoryPort.findById(id);
    }

    @Override
    public List<OrderItem> obtenerPorOrderId(Integer orderId) {
        return orderItemRepositoryPort.findByOrderId(orderId);
    }

    @Override
    public OrderItem crearOrderItem(OrderItem orderItem) {
        return transactionPort.executeInTransaction(() -> orderItemRepositoryPort.save(orderItem));
    }

    @Override
    public OrderItem crearOrderItemCalculado(OrderItemDTO dto) {
        OrderItem item = new OrderItem();
        populateCalculatedFields(item, dto);
        return crearOrderItem(item);
    }

    @Override
    public OrderItem actualizarOrderItem(Integer id, OrderItem orderItem) {
        return transactionPort.executeInTransaction(() -> {
            if (!orderItemRepositoryPort.existsById(id)) {
                throw new IllegalArgumentException("OrderItem no encontrado");
            }
            orderItem.setId(id);
            return orderItemRepositoryPort.save(orderItem);
        });
    }

    @Override
    public OrderItem actualizarOrderItemCalculado(Integer id, OrderItemDTO dto) {
        OrderItem item = new OrderItem();
        populateCalculatedFields(item, dto);
        return actualizarOrderItem(id, item);
    }

    @Override
    public void eliminarOrderItem(Integer id) {
        transactionPort.executeInTransactionVoid(() -> {
            if (!orderItemRepositoryPort.existsById(id)) {
                throw new IllegalArgumentException("OrderItem no encontrado");
            }
            orderItemRepositoryPort.deleteById(id);
        });
    }

    private void populateCalculatedFields(OrderItem orderItem, OrderItemDTO dto) {
        BigDecimal unitPrice = BigDecimal.ZERO;
        BigDecimal sizeExtra = BigDecimal.ZERO;
        String itemType = dto.getItemType() != null ? dto.getItemType().toUpperCase() : ITEM_TYPE_PIZZA;

        if (ITEM_TYPE_PIZZA.equals(itemType) && dto.getPizzaId() != null) {
            unitPrice = catalogPricingPort.getPizzaBasePrice(dto.getPizzaId());
            if (dto.getSizeId() != null) {
                sizeExtra = catalogPricingPort.getSizeExtraCost(dto.getSizeId());
            }
        } else if ("EXTRA".equals(itemType) && dto.getExtraId() != null) {
            unitPrice = catalogPricingPort.getExtraPrice(dto.getExtraId());
        }

        orderItem.setOrderId(dto.getOrderId());
        orderItem.setPizzaId(dto.getPizzaId());
        orderItem.setExtraId(dto.getExtraId());
        orderItem.setItemType(itemType);
        orderItem.setSizeId(dto.getSizeId());
        orderItem.applyPricing(unitPrice, sizeExtra, dto.getQuantity() != null ? dto.getQuantity() : 1);
    }
}
