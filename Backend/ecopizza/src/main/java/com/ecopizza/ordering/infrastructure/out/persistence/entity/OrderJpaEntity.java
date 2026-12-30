package com.ecopizza.ordering.infrastructure.out.persistence.entity;

import com.ecopizza.ordering.domain.model.Order;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "orders")
@Getter
@Setter
@NoArgsConstructor
public class OrderJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    private Integer userId;
    private Integer addressId;

    @Enumerated(EnumType.STRING)
    private Order.OrderStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "delivery_type")
    private Order.DeliveryType deliveryType;

    private Integer paymentMethodId;
    private Integer promotionId;
    private BigDecimal subtotal;
    private BigDecimal deliveryFee;
    private BigDecimal discount;
    private BigDecimal total;
    private String notes;

    @Column(name = "promo_code")
    private String promoCode;

    @Column(name = "stockSettled", length = 20)
    private String stockSettled = "DEDUCTED";

    private LocalDateTime estimatedDelivery;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @Embedded
    private ElectronicReceiptEmbeddable receipt = new ElectronicReceiptEmbeddable();

    @Embedded
    private CreditNoteEmbeddable creditNote = new CreditNoteEmbeddable();

    @PrePersist
    protected void onCreate() {
        if (stockSettled == null) stockSettled = "DEDUCTED";
        if (receipt == null) receipt = new ElectronicReceiptEmbeddable();
        if (receipt.getWantsBoleta() == null) receipt.setWantsBoleta(false);
        if (creditNote == null) creditNote = new CreditNoteEmbeddable();
        if (createdAt == null) createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        if (receipt == null) receipt = new ElectronicReceiptEmbeddable();
        if (receipt.getWantsBoleta() == null) receipt.setWantsBoleta(false);
        if (creditNote == null) creditNote = new CreditNoteEmbeddable();
        updatedAt = LocalDateTime.now();
    }
}
