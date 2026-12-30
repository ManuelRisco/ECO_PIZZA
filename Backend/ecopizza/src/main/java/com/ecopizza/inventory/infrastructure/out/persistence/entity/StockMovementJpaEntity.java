package com.ecopizza.inventory.infrastructure.out.persistence.entity;

import com.ecopizza.inventory.domain.model.StockMovement;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "stock_movements")
@Getter
@Setter
@NoArgsConstructor
public class StockMovementJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StockMovement.ItemType itemType;

    private Integer ingredientId;
    private Integer extraId;
    private Integer sizeId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StockMovement.MovementType movementType;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal quantity;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal previousStock;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal newStock;

    @Column(nullable = false, precision = 10, scale = 4)
    private BigDecimal unitCost = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalCost = BigDecimal.ZERO;

    @Column(length = 30)
    private String referenceType;

    private Integer referenceId;

    @Column(length = 255)
    private String reason;

    private Integer userId;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (unitCost == null) {
            unitCost = BigDecimal.ZERO;
        }
        if (totalCost == null) {
            totalCost = BigDecimal.ZERO;
        }
    }
}
