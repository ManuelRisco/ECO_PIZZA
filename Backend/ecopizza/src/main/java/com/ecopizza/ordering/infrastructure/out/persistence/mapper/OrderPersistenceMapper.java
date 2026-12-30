package com.ecopizza.ordering.infrastructure.out.persistence.mapper;

import com.ecopizza.billing.domain.model.CreditNoteInfo;
import com.ecopizza.billing.domain.model.ElectronicReceiptInfo;
import com.ecopizza.ordering.domain.model.Order;
import com.ecopizza.ordering.infrastructure.out.persistence.entity.CreditNoteEmbeddable;
import com.ecopizza.ordering.infrastructure.out.persistence.entity.ElectronicReceiptEmbeddable;
import com.ecopizza.ordering.infrastructure.out.persistence.entity.OrderJpaEntity;

public final class OrderPersistenceMapper {

    private OrderPersistenceMapper() {
    }

    public static Order toDomain(OrderJpaEntity e) {
        if (e == null) {
            return null;
        }
        Order d = new Order(
                e.getId(),
                e.getUserId(),
                e.getAddressId(),
                e.getStatus(),
                e.getDeliveryType(),
                e.getPaymentMethodId(),
                e.getSubtotal(),
                e.getDeliveryFee(),
                e.getDiscount(),
                e.getTotal(),
                e.getNotes(),
                e.getPromoCode(),
                e.getEstimatedDelivery(),
                e.getCreatedAt(),
                e.getUpdatedAt()
        );
        d.setPromotionId(e.getPromotionId());
        d.setStockSettled(e.getStockSettled());

        ElectronicReceiptEmbeddable r = e.getReceipt();
        if (r != null) {
            d.setReceipt(new ElectronicReceiptInfo(
                    r.getWantsBoleta(),
                    r.getBoletaTipoComprobante(),
                    r.getBoletaSerie(),
                    r.getBoletaNumero(),
                    r.getBoletaClienteDni(),
                    r.getBoletaClienteNombre(),
                    r.getBoletaClienteDireccion(),
                    r.getBoletaPdfUrl(),
                    r.getBoletaXmlUrl(),
                    r.getBoletaCdrUrl(),
                    r.getBoletaEnlace(),
                    r.getBoletaHash(),
                    r.getBoletaQr(),
                    r.getBoletaEstado(),
                    r.getBoletaError(),
                    r.getBoletaTotalGravada(),
                    r.getBoletaTotalIgv(),
                    r.getBoletaEmitidaAt()
            ));
        }

        CreditNoteEmbeddable nc = e.getCreditNote();
        if (nc != null) {
            d.setCreditNote(new CreditNoteInfo(
                    nc.getNcSerie(),
                    nc.getNcNumero(),
                    nc.getNcTipoNota(),
                    nc.getNcMotivo(),
                    nc.getNcPdfUrl(),
                    nc.getNcXmlUrl(),
                    nc.getNcCdrUrl(),
                    nc.getNcEnlace(),
                    nc.getNcHash(),
                    nc.getNcQr(),
                    nc.getNcEstado(),
                    nc.getNcError(),
                    nc.getNcEmitidaAt()
            ));
        }
        return d;
    }

    public static OrderJpaEntity toEntity(Order d) {
        if (d == null) {
            return null;
        }
        OrderJpaEntity e = new OrderJpaEntity();
        e.setId(d.getId());
        e.setUserId(d.getUserId());
        e.setAddressId(d.getAddressId());
        e.setStatus(d.getStatus());
        e.setDeliveryType(d.getDeliveryType());
        e.setPaymentMethodId(d.getPaymentMethodId());
        e.setPromotionId(d.getPromotionId());
        e.setSubtotal(d.getSubtotal());
        e.setDeliveryFee(d.getDeliveryFee());
        e.setDiscount(d.getDiscount());
        e.setTotal(d.getTotal());
        e.setNotes(d.getNotes());
        e.setPromoCode(d.getPromoCode());
        e.setStockSettled(d.getStockSettled());
        e.setEstimatedDelivery(d.getEstimatedDelivery());
        e.setCreatedAt(d.getCreatedAt());
        e.setUpdatedAt(d.getUpdatedAt());

        ElectronicReceiptInfo r = d.getReceipt();
        ElectronicReceiptEmbeddable re = new ElectronicReceiptEmbeddable();
        re.setWantsBoleta(r.getWantsBoleta());
        re.setBoletaTipoComprobante(r.getBoletaTipoComprobante());
        re.setBoletaSerie(r.getBoletaSerie());
        re.setBoletaNumero(r.getBoletaNumero());
        re.setBoletaClienteDni(r.getBoletaClienteDni());
        re.setBoletaClienteNombre(r.getBoletaClienteNombre());
        re.setBoletaClienteDireccion(r.getBoletaClienteDireccion());
        re.setBoletaPdfUrl(r.getBoletaPdfUrl());
        re.setBoletaXmlUrl(r.getBoletaXmlUrl());
        re.setBoletaCdrUrl(r.getBoletaCdrUrl());
        re.setBoletaEnlace(r.getBoletaEnlace());
        re.setBoletaHash(r.getBoletaHash());
        re.setBoletaQr(r.getBoletaQr());
        re.setBoletaEstado(r.getBoletaEstado());
        re.setBoletaError(r.getBoletaError());
        re.setBoletaTotalGravada(r.getBoletaTotalGravada());
        re.setBoletaTotalIgv(r.getBoletaTotalIgv());
        re.setBoletaEmitidaAt(r.getBoletaEmitidaAt());
        e.setReceipt(re);

        CreditNoteInfo nc = d.getCreditNote();
        CreditNoteEmbeddable nce = new CreditNoteEmbeddable();
        nce.setNcSerie(nc.getNcSerie());
        nce.setNcNumero(nc.getNcNumero());
        nce.setNcTipoNota(nc.getNcTipoNota());
        nce.setNcMotivo(nc.getNcMotivo());
        nce.setNcPdfUrl(nc.getNcPdfUrl());
        nce.setNcXmlUrl(nc.getNcXmlUrl());
        nce.setNcCdrUrl(nc.getNcCdrUrl());
        nce.setNcEnlace(nc.getNcEnlace());
        nce.setNcHash(nc.getNcHash());
        nce.setNcQr(nc.getNcQr());
        nce.setNcEstado(nc.getNcEstado());
        nce.setNcError(nc.getNcError());
        nce.setNcEmitidaAt(nc.getNcEmitidaAt());
        e.setCreditNote(nce);
        return e;
    }
}
