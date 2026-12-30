package com.ecopizza.ordering.application.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class CheckoutRequestDTO {

    @Valid
    @NotNull(message = "El pedido es obligatorio")
    private OrderDTO order;

    @Valid
    private AddressDTO address;

    @Valid
    @NotEmpty(message = "Debe haber al menos un artículo en el pedido")
    private List<CheckoutItemDTO> items;

    @Valid
    @NotNull(message = "Los datos de pago son obligatorios")
    private PaymentDTO payment;

    // ==== Opciones de Comprobante Electrónico SUNAT (Boleta BBB1 / Factura FFF1) ====
    private Boolean wantsBoleta;
    private Integer tipoComprobante;
    private String clienteDni;
    private String clienteRuc;
    private String clienteNombre;
    private String clienteDireccion;
    private Boolean ageVerified;
    private Boolean rucVerified;

    @Getter
    @Setter
    @NoArgsConstructor
    public static class AddressDTO {
        @NotBlank(message = "La línea 1 de la dirección es obligatoria")
        private String line1;

        @NotBlank(message = "La ciudad es obligatoria")
        private String city;

        @NotBlank(message = "El distrito es obligatorio")
        private String district;

        private String reference;
        private Boolean isDefault;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class CheckoutItemDTO {
        @NotBlank(message = "El tipo de artículo es obligatorio")
        private String itemType; // "EXTRA" o "PIZZA"

        private Integer pizzaId;
        private Integer extraId;
        private Integer sizeId;

        @NotNull(message = "La cantidad es obligatoria")
        @Min(value = 1, message = "La cantidad mínima es 1")
        private Integer quantity;

        @NotNull(message = "El precio unitario es obligatorio")
        @DecimalMin(value = "0.0", inclusive = false, message = "El precio unitario debe ser mayor a 0")
        private BigDecimal unitPrice;

        @NotNull(message = "El total de línea es obligatorio")
        private BigDecimal lineTotal;

        private List<Integer> extraIngredientIds;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class PaymentDTO {
        @NotNull(message = "El método de pago es obligatorio")
        private Integer paymentMethodId;

        @NotNull(message = "El monto a pagar es obligatorio")
        @DecimalMin(value = "0.0", inclusive = false, message = "El monto debe ser mayor a 0")
        private BigDecimal amount;

        @NotBlank(message = "El estado del pago es obligatorio")
        private String status;

        private String transactionId;

        // Campos opcionales de pasarela oficial Mercado Pago (token PCI-DSS de Card Brick o Yape SDK)
        private String mercadoPagoToken;
        private String mercadoPagoPaymentMethodId;
        private String mercadoPagoIssuerId;
        private Integer mercadoPagoInstallments;
        private String mercadoPagoPayerEmail;
        private String mercadoPagoPayerDocType;
        private String mercadoPagoPayerDocNumber;
        private String mercadoPagoPayerPhone;
    }
}
