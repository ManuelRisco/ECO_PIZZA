package com.ecopizza.inventory.application.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class OrderLossCandidateDTO {
    private Integer orderId;
    private String status;
    private String deliveryType;
    private String stockSettled;
    private String customerName;
    private String customerEmail;
    private BigDecimal total;
    private String notes;
    private LocalDateTime createdAt;
    private List<OrderLossCandidateItemDTO> items;

    @Getter
    @Setter
    @NoArgsConstructor
    public static class OrderLossCandidateItemDTO {
        private Integer orderItemId;
        private String itemType;
        private Integer pizzaId;
        private Integer extraId;
        private Integer sizeId;
        private String itemName;
        private Integer quantity;
        private BigDecimal unitPrice;
        private BigDecimal lineTotal;
        private BigDecimal unitCost;
        private BigDecimal lineCost;
        private List<String> extras;
    }
}
