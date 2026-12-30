package com.ecopizza.notifications.application.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class StockAlertDTO {

    private Integer id;
    private String itemType;
    private Integer itemId;
    private String itemName;
    private String unit;
    private String movementDirection;
    private String movementType;
    private BigDecimal previousStock;
    private BigDecimal movementQuantity;
    private BigDecimal newStock;
    private BigDecimal minStock;
    private BigDecimal deficitAmount;
    private String alertLevel;
    private String referenceType;
    private Integer referenceId;
    private String reason;
    private boolean resolved;
    private boolean emailSent;
    private String emailRecipients;
    private String emailError;
    private LocalDateTime createdAt;
    private LocalDateTime sentAt;
    private LocalDateTime resolvedAt;
    private BigDecimal resolvedByStock;
}
