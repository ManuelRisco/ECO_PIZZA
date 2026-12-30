package com.ecopizza.ordering.application.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class OrderCompleteDTO {
    private Integer id;
    private Integer userId;
    private String userName;
    private String userEmail;
    private String userPhone;
    private String userDni;
    private String userRuc;

    private Integer addressId;
    private String addressLine1;
    private String addressCity;
    private String addressDistrict;
    private String addressReference;

    private String deliveryType;
    private String status;

    private Integer paymentMethodId;
    private String paymentMethodName;

    private BigDecimal subtotal;
    private BigDecimal deliveryFee;
    private BigDecimal discount;
    private BigDecimal total;

    private String promoCode;

    private String notes;
    private LocalDateTime estimatedDelivery;
    private LocalDateTime createdAt;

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

    private List<OrderItemCompleteDTO> items;

    @Getter
    @Setter
    @NoArgsConstructor
    public static class OrderItemCompleteDTO {
        private Integer id;
        private Integer pizzaId;
        private Integer extraId;
        private String itemType;
        private String pizzaName;
        private String extraName;
        private Integer sizeId;
        private String sizeName;
        private Integer quantity;
        private BigDecimal unitPrice;
        private BigDecimal lineTotal;
        private List<String> extras;
    }
}
