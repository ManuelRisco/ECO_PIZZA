package com.ecopizza.ordering.application.dto;

import com.ecopizza.ordering.domain.model.Order;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class OrderDTO {
    private Integer id;
    private Integer userId;
    private Integer addressId;
    private String status;
    private String deliveryType;

    @NotNull(message = "El ID del método de pago es obligatorio")
    private Integer paymentMethodId;

    private Integer promotionId;

    @NotNull(message = "El subtotal es obligatorio")
    @DecimalMin(value = "0.0", inclusive = true, message = "El subtotal no puede ser negativo")
    private BigDecimal subtotal;

    @NotNull(message = "La tarifa de entrega es obligatoria")
    @DecimalMin(value = "0.0", inclusive = true, message = "La tarifa de entrega no puede ser negativa")
    private BigDecimal deliveryFee;

    private BigDecimal discount;

    @NotNull(message = "El total es obligatorio")
    @DecimalMin(value = "0.0", inclusive = true, message = "El total no puede ser negativo")
    private BigDecimal total;

    private String notes;
    private String promoCode;
    private LocalDateTime estimatedDelivery;
    private LocalDateTime createdAt;

    private Boolean emailSent;
    private String emailSentTo;
    private Boolean adminEmailSent;

    private Boolean wantsBoleta;
    private Integer boletaTipoComprobante;
    private String boletaSerie;
    private Integer boletaNumero;
    private String boletaComprobante;
    private String boletaClienteDni;
    private String boletaClienteNombre;
    private String boletaClienteDireccion;
    private String boletaPdfUrl;
    private String boletaXmlUrl;
    private String boletaCdrUrl;
    private String boletaEnlace;
    private String boletaHash;
    private String boletaQr;
    private String boletaEstado;
    private String boletaError;
    private BigDecimal boletaTotalGravada;
    private BigDecimal boletaTotalIgv;
    private LocalDateTime boletaEmitidaAt;

    private String ncSerie;
    private Integer ncNumero;
    private String ncComprobante;
    private Integer ncTipoNota;
    private String ncMotivo;
    private String ncPdfUrl;
    private String ncXmlUrl;
    private String ncCdrUrl;
    private String ncEnlace;
    private String ncHash;
    private String ncQr;
    private String ncEstado;
    private String ncError;
    private LocalDateTime ncEmitidaAt;

    public OrderDTO(Order order) {
        this.id = order.getId();
        this.userId = order.getUserId();
        this.addressId = order.getAddressId();
        this.status = order.getStatus() != null ? order.getStatus().name() : null;
        this.deliveryType = order.getDeliveryType() != null ? order.getDeliveryType().name() : null;
        this.paymentMethodId = order.getPaymentMethodId();
        this.promotionId = order.getPromotionId();
        this.subtotal = order.getSubtotal();
        this.deliveryFee = order.getDeliveryFee();
        this.discount = order.getDiscount();
        this.total = order.getTotal();
        this.notes = order.getNotes();
        this.promoCode = order.getPromoCode();
        this.estimatedDelivery = order.getEstimatedDelivery();
        this.createdAt = order.getCreatedAt();
        this.wantsBoleta = Boolean.TRUE.equals(order.getWantsBoleta());
        this.boletaTipoComprobante = order.getBoletaTipoComprobante();
        this.boletaSerie = order.getBoletaSerie();
        this.boletaNumero = order.getBoletaNumero();
        if (order.getBoletaSerie() != null && order.getBoletaNumero() != null) {
            this.boletaComprobante = order.getBoletaSerie() + "-" + String.format("%06d", order.getBoletaNumero());
        }
        this.boletaClienteDni = order.getBoletaClienteDni();
        this.boletaClienteNombre = order.getBoletaClienteNombre();
        this.boletaClienteDireccion = order.getBoletaClienteDireccion();
        this.boletaPdfUrl = order.getBoletaPdfUrl();
        this.boletaXmlUrl = order.getBoletaXmlUrl();
        this.boletaCdrUrl = order.getBoletaCdrUrl();
        this.boletaEnlace = order.getBoletaEnlace();
        this.boletaHash = order.getBoletaHash();
        this.boletaQr = order.getBoletaQr();
        this.boletaEstado = order.getBoletaEstado();
        this.boletaError = order.getBoletaError();
        this.boletaTotalGravada = order.getBoletaTotalGravada();
        this.boletaTotalIgv = order.getBoletaTotalIgv();
        this.boletaEmitidaAt = order.getBoletaEmitidaAt();
        this.ncSerie = order.getNcSerie();
        this.ncNumero = order.getNcNumero();
        if (order.getNcSerie() != null && order.getNcNumero() != null) {
            this.ncComprobante = order.getNcSerie() + "-" + String.format("%06d", order.getNcNumero());
        }
        this.ncTipoNota = order.getNcTipoNota();
        this.ncMotivo = order.getNcMotivo();
        this.ncPdfUrl = order.getNcPdfUrl();
        this.ncXmlUrl = order.getNcXmlUrl();
        this.ncCdrUrl = order.getNcCdrUrl();
        this.ncEnlace = order.getNcEnlace();
        this.ncHash = order.getNcHash();
        this.ncQr = order.getNcQr();
        this.ncEstado = order.getNcEstado();
        this.ncError = order.getNcError();
        this.ncEmitidaAt = order.getNcEmitidaAt();
    }
}
