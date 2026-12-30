package com.ecopizza.ordering.domain.model;

import com.ecopizza.billing.domain.model.CreditNoteInfo;
import com.ecopizza.billing.domain.model.ElectronicReceiptInfo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Order {

    private Integer id;
    private Integer userId;
    private Integer addressId;
    private OrderStatus status;
    private DeliveryType deliveryType;
    private Integer paymentMethodId;
    private Integer promotionId;
    private BigDecimal subtotal;
    private BigDecimal deliveryFee;
    private BigDecimal discount;
    private BigDecimal total;
    private String notes;
    private String promoCode;
    private String stockSettled = "DEDUCTED";
    private LocalDateTime estimatedDelivery;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private ElectronicReceiptInfo receipt = new ElectronicReceiptInfo();
    private CreditNoteInfo creditNote = new CreditNoteInfo();

    public enum OrderStatus {
        PENDING,
        CONFIRMED,
        PREPARING,
        OUT_FOR_DELIVERY,
        DELIVERED,
        CANCELLED
    }

    public enum DeliveryType {
        PICKUP,
        DELIVERY
    }

    public Order() {
    }

    public Order(Integer id, Integer userId, Integer addressId, OrderStatus status,
                 DeliveryType deliveryType, Integer paymentMethodId, BigDecimal subtotal,
                 BigDecimal deliveryFee, BigDecimal discount, BigDecimal total, String notes,
                 String promoCode, LocalDateTime estimatedDelivery, LocalDateTime createdAt,
                 LocalDateTime updatedAt) {
        this.id = id;
        this.userId = userId;
        this.addressId = addressId;
        this.status = status;
        this.deliveryType = deliveryType;
        this.paymentMethodId = paymentMethodId;
        this.subtotal = subtotal;
        this.deliveryFee = deliveryFee;
        this.discount = discount;
        this.total = total;
        this.notes = notes;
        this.promoCode = promoCode;
        this.estimatedDelivery = estimatedDelivery;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public boolean belongsTo(Integer actorUserId) {
        return actorUserId != null && actorUserId.equals(this.userId);
    }

    public boolean isStockDeducted() {
        return "DEDUCTED".equalsIgnoreCase(this.stockSettled);
    }

    public void markStockReturned() {
        this.stockSettled = "RETURNED";
    }

    public void markStockLossRecorded() {
        this.stockSettled = "LOSS_RECORDED";
    }

    public void cancelPendingReceiptIfNotIssued() {
        getReceipt().markCancelledWithoutEmission();
    }

    public boolean hasIssuedReceipt() {
        return getReceipt().getBoletaNumero() != null;
    }

    public boolean hasIssuedCreditNote() {
        return getCreditNote().getNcNumero() != null;
    }

    public boolean requiresCreditNoteOnCancellation() {
        return this.status == OrderStatus.CANCELLED && hasIssuedReceipt() && !hasIssuedCreditNote();
    }

    public void applyTotals(BigDecimal newSubtotal, BigDecimal newDeliveryFee, BigDecimal newDiscount) {
        BigDecimal safeSub = newSubtotal != null ? newSubtotal : BigDecimal.ZERO;
        BigDecimal safeFee = newDeliveryFee != null ? newDeliveryFee : BigDecimal.ZERO;
        BigDecimal safeDisc = newDiscount != null ? newDiscount : BigDecimal.ZERO;
        this.subtotal = safeSub;
        this.deliveryFee = safeFee;
        this.discount = safeDisc;
        BigDecimal calculated = safeSub.add(safeFee).subtract(safeDisc);
        this.total = calculated.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : calculated;
    }

    public OrderStatus transitionTo(OrderStatus nextStatus) {
        OrderStatus previous = this.status;
        if (nextStatus == OrderStatus.CANCELLED) {
            cancelPendingReceiptIfNotIssued();
        }
        this.status = nextStatus;
        return previous;
    }

    public void mergeUpdatesFrom(Order partial) {
        if (partial == null) return;
        if (partial.getUserId() != null) this.userId = partial.getUserId();
        if (partial.getAddressId() != null) this.addressId = partial.getAddressId();
        if (partial.getStatus() != null) this.status = partial.getStatus();
        if (partial.getDeliveryType() != null) this.deliveryType = partial.getDeliveryType();
        if (partial.getPaymentMethodId() != null) this.paymentMethodId = partial.getPaymentMethodId();
        if (partial.getPromotionId() != null) this.promotionId = partial.getPromotionId();
        if (partial.getSubtotal() != null) this.subtotal = partial.getSubtotal();
        if (partial.getDeliveryFee() != null) this.deliveryFee = partial.getDeliveryFee();
        if (partial.getDiscount() != null) this.discount = partial.getDiscount();
        if (partial.getTotal() != null) this.total = partial.getTotal();
        if (partial.getNotes() != null) this.notes = partial.getNotes();
        if (partial.getPromoCode() != null) this.promoCode = partial.getPromoCode();
        if (partial.getStockSettled() != null) this.stockSettled = partial.getStockSettled();
        if (partial.getEstimatedDelivery() != null) this.estimatedDelivery = partial.getEstimatedDelivery();

        getReceipt().mergeNonNullFrom(partial.getReceipt());
        getCreditNote().mergeNonNullFrom(partial.getCreditNote());
    }

    public ElectronicReceiptInfo getReceipt() {
        if (this.receipt == null) {
            this.receipt = new ElectronicReceiptInfo();
        }
        return this.receipt;
    }

    public void setReceipt(ElectronicReceiptInfo receipt) {
        this.receipt = receipt != null ? receipt : new ElectronicReceiptInfo();
    }

    public CreditNoteInfo getCreditNote() {
        if (this.creditNote == null) {
            this.creditNote = new CreditNoteInfo();
        }
        return this.creditNote;
    }

    public void setCreditNote(CreditNoteInfo creditNote) {
        this.creditNote = creditNote != null ? creditNote : new CreditNoteInfo();
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Integer getUserId() { return userId; }
    public void setUserId(Integer userId) { this.userId = userId; }
    public Integer getAddressId() { return addressId; }
    public void setAddressId(Integer addressId) { this.addressId = addressId; }
    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }
    public DeliveryType getDeliveryType() { return deliveryType; }
    public void setDeliveryType(DeliveryType deliveryType) { this.deliveryType = deliveryType; }
    public Integer getPaymentMethodId() { return paymentMethodId; }
    public void setPaymentMethodId(Integer paymentMethodId) { this.paymentMethodId = paymentMethodId; }
    public Integer getPromotionId() { return promotionId; }
    public void setPromotionId(Integer promotionId) { this.promotionId = promotionId; }
    public BigDecimal getSubtotal() { return subtotal; }
    public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }
    public BigDecimal getDeliveryFee() { return deliveryFee; }
    public void setDeliveryFee(BigDecimal deliveryFee) { this.deliveryFee = deliveryFee; }
    public BigDecimal getDiscount() { return discount; }
    public void setDiscount(BigDecimal discount) { this.discount = discount; }
    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = total; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public String getPromoCode() { return promoCode; }
    public void setPromoCode(String promoCode) { this.promoCode = promoCode; }
    public String getStockSettled() { return stockSettled; }
    public void setStockSettled(String stockSettled) { this.stockSettled = stockSettled; }
    public LocalDateTime getEstimatedDelivery() { return estimatedDelivery; }
    public void setEstimatedDelivery(LocalDateTime estimatedDelivery) { this.estimatedDelivery = estimatedDelivery; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    // ==== Accesores delegados de Boleta/Factura Electrónica ====
    public Boolean getWantsBoleta() { return getReceipt().getWantsBoleta(); }
    public void setWantsBoleta(Boolean wantsBoleta) { getReceipt().setWantsBoleta(wantsBoleta); }
    public Integer getBoletaTipoComprobante() { return getReceipt().getBoletaTipoComprobante(); }
    public void setBoletaTipoComprobante(Integer boletaTipoComprobante) { getReceipt().setBoletaTipoComprobante(boletaTipoComprobante); }
    public String getBoletaSerie() { return getReceipt().getBoletaSerie(); }
    public void setBoletaSerie(String boletaSerie) { getReceipt().setBoletaSerie(boletaSerie); }
    public Integer getBoletaNumero() { return getReceipt().getBoletaNumero(); }
    public void setBoletaNumero(Integer boletaNumero) { getReceipt().setBoletaNumero(boletaNumero); }
    public String getBoletaClienteDni() { return getReceipt().getBoletaClienteDni(); }
    public void setBoletaClienteDni(String boletaClienteDni) { getReceipt().setBoletaClienteDni(boletaClienteDni); }
    public String getBoletaClienteNombre() { return getReceipt().getBoletaClienteNombre(); }
    public void setBoletaClienteNombre(String boletaClienteNombre) { getReceipt().setBoletaClienteNombre(boletaClienteNombre); }
    public String getBoletaClienteDireccion() { return getReceipt().getBoletaClienteDireccion(); }
    public void setBoletaClienteDireccion(String boletaClienteDireccion) { getReceipt().setBoletaClienteDireccion(boletaClienteDireccion); }
    public String getBoletaPdfUrl() { return getReceipt().getBoletaPdfUrl(); }
    public void setBoletaPdfUrl(String boletaPdfUrl) { getReceipt().setBoletaPdfUrl(boletaPdfUrl); }
    public String getBoletaXmlUrl() { return getReceipt().getBoletaXmlUrl(); }
    public void setBoletaXmlUrl(String boletaXmlUrl) { getReceipt().setBoletaXmlUrl(boletaXmlUrl); }
    public String getBoletaCdrUrl() { return getReceipt().getBoletaCdrUrl(); }
    public void setBoletaCdrUrl(String boletaCdrUrl) { getReceipt().setBoletaCdrUrl(boletaCdrUrl); }
    public String getBoletaEnlace() { return getReceipt().getBoletaEnlace(); }
    public void setBoletaEnlace(String boletaEnlace) { getReceipt().setBoletaEnlace(boletaEnlace); }
    public String getBoletaHash() { return getReceipt().getBoletaHash(); }
    public void setBoletaHash(String boletaHash) { getReceipt().setBoletaHash(boletaHash); }
    public String getBoletaQr() { return getReceipt().getBoletaQr(); }
    public void setBoletaQr(String boletaQr) { getReceipt().setBoletaQr(boletaQr); }
    public String getBoletaEstado() { return getReceipt().getBoletaEstado(); }
    public void setBoletaEstado(String boletaEstado) { getReceipt().setBoletaEstado(boletaEstado); }
    public String getBoletaError() { return getReceipt().getBoletaError(); }
    public void setBoletaError(String boletaError) { getReceipt().setBoletaError(boletaError); }
    public BigDecimal getBoletaTotalGravada() { return getReceipt().getBoletaTotalGravada(); }
    public void setBoletaTotalGravada(BigDecimal boletaTotalGravada) { getReceipt().setBoletaTotalGravada(boletaTotalGravada); }
    public BigDecimal getBoletaTotalIgv() { return getReceipt().getBoletaTotalIgv(); }
    public void setBoletaTotalIgv(BigDecimal boletaTotalIgv) { getReceipt().setBoletaTotalIgv(boletaTotalIgv); }
    public LocalDateTime getBoletaEmitidaAt() { return getReceipt().getBoletaEmitidaAt(); }
    public void setBoletaEmitidaAt(LocalDateTime boletaEmitidaAt) { getReceipt().setBoletaEmitidaAt(boletaEmitidaAt); }

    // ==== Accesores delegados de Nota de Crédito Electrónica ====
    public String getNcSerie() { return getCreditNote().getNcSerie(); }
    public void setNcSerie(String ncSerie) { getCreditNote().setNcSerie(ncSerie); }
    public Integer getNcNumero() { return getCreditNote().getNcNumero(); }
    public void setNcNumero(Integer ncNumero) { getCreditNote().setNcNumero(ncNumero); }
    public Integer getNcTipoNota() { return getCreditNote().getNcTipoNota(); }
    public void setNcTipoNota(Integer ncTipoNota) { getCreditNote().setNcTipoNota(ncTipoNota); }
    public String getNcMotivo() { return getCreditNote().getNcMotivo(); }
    public void setNcMotivo(String ncMotivo) { getCreditNote().setNcMotivo(ncMotivo); }
    public String getNcPdfUrl() { return getCreditNote().getNcPdfUrl(); }
    public void setNcPdfUrl(String ncPdfUrl) { getCreditNote().setNcPdfUrl(ncPdfUrl); }
    public String getNcXmlUrl() { return getCreditNote().getNcXmlUrl(); }
    public void setNcXmlUrl(String ncXmlUrl) { getCreditNote().setNcXmlUrl(ncXmlUrl); }
    public String getNcCdrUrl() { return getCreditNote().getNcCdrUrl(); }
    public void setNcCdrUrl(String ncCdrUrl) { getCreditNote().setNcCdrUrl(ncCdrUrl); }
    public String getNcEnlace() { return getCreditNote().getNcEnlace(); }
    public void setNcEnlace(String ncEnlace) { getCreditNote().setNcEnlace(ncEnlace); }
    public String getNcHash() { return getCreditNote().getNcHash(); }
    public void setNcHash(String ncHash) { getCreditNote().setNcHash(ncHash); }
    public String getNcQr() { return getCreditNote().getNcQr(); }
    public void setNcQr(String ncQr) { getCreditNote().setNcQr(ncQr); }
    public String getNcEstado() { return getCreditNote().getNcEstado(); }
    public void setNcEstado(String ncEstado) { getCreditNote().setNcEstado(ncEstado); }
    public String getNcError() { return getCreditNote().getNcError(); }
    public void setNcError(String ncError) { getCreditNote().setNcError(ncError); }
    public LocalDateTime getNcEmitidaAt() { return getCreditNote().getNcEmitidaAt(); }
    public void setNcEmitidaAt(LocalDateTime ncEmitidaAt) { getCreditNote().setNcEmitidaAt(ncEmitidaAt); }
}
