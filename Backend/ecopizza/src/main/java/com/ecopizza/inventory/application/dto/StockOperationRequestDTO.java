package com.ecopizza.inventory.application.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
public class StockOperationRequestDTO {
    private String itemType; // "INGREDIENT" o "EXTRA"
    private Integer itemId;
    private BigDecimal quantity; // Cantidad a sumar en restock, o nuevo stock físico en adjust
    private BigDecimal unitCost; // Opcional: actualizar costo unitario al comprar
    private BigDecimal minStock; // Opcional: actualizar stock mínimo
    private String reason;
}
