package com.ecopizza.ordering.application.dto;

import com.ecopizza.ordering.domain.model.OrderTracking;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class OrderTrackingDTO {
    private Integer id;
    private Integer orderId;
    private String status;
    private String description;
    private LocalDateTime createdAt;

    public OrderTrackingDTO(OrderTracking orderTracking) {
        this.id = orderTracking.getId();
        this.orderId = orderTracking.getOrderId();
        this.status = orderTracking.getStatus() != null ? orderTracking.getStatus().name() : null;
        this.description = orderTracking.getDescription();
        this.createdAt = orderTracking.getCreatedAt();
    }
}
