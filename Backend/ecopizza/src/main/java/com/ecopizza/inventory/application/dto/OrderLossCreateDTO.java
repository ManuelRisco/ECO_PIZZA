package com.ecopizza.inventory.application.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class OrderLossCreateDTO {
    private Integer orderId;
    private String category;
    private String reason;
    private LocalDateTime lossDate;
    private Boolean restoreUnselectedStock = true;
    private Boolean deductStockIfPending = true;
    private List<OrderLossItemDTO> items;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OrderLossItemDTO {
        private Integer orderItemId;
        private Integer quantity;
    }
}
