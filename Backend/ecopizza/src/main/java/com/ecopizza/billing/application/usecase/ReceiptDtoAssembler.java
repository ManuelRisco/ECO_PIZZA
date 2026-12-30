package com.ecopizza.billing.application.usecase;

import com.ecopizza.billing.application.dto.BoletaEmisionDTO;
import com.ecopizza.billing.application.dto.NotaCreditoEmisionDTO;
import com.ecopizza.billing.domain.valueobject.BillingSeriesConfig;
import com.ecopizza.ordering.domain.model.Order;

public final class ReceiptDtoAssembler {

    private ReceiptDtoAssembler() {
    }

    public static BoletaEmisionDTO buildBoletaResultFromOrder(Order order, BillingSeriesConfig seriesConfig) {
        String serie = order.getBoletaSerie() != null ? order.getBoletaSerie() : seriesConfig.boletaSerie();
        int numero = order.getBoletaNumero() != null ? order.getBoletaNumero() : 1;
        String comprobante = serie + "-" + String.format("%06d", numero);
        return new BoletaEmisionDTO(
                order.getId(),
                serie,
                numero,
                comprobante,
                order.getBoletaClienteDni(),
                order.getBoletaClienteNombre(),
                order.getBoletaClienteDireccion(),
                order.getBoletaTotalGravada(),
                order.getBoletaTotalIgv(),
                order.getTotal(),
                order.getBoletaPdfUrl(),
                order.getBoletaXmlUrl(),
                order.getBoletaCdrUrl(),
                order.getBoletaEnlace(),
                order.getBoletaHash(),
                order.getBoletaQr(),
                order.getBoletaEstado(),
                order.getBoletaEmitidaAt()
        );
    }

    public static NotaCreditoEmisionDTO buildNotaCreditoResultFromOrder(Order order, BillingSeriesConfig seriesConfig) {
        String serie = order.getNcSerie() != null ? order.getNcSerie() : seriesConfig.creditNoteSerie();
        int numero = order.getNcNumero() != null ? order.getNcNumero() : 1;
        String comprobante = serie + "-" + String.format("%06d", numero);
        String boletaMod = (order.getBoletaSerie() != null && order.getBoletaNumero() != null)
                ? order.getBoletaSerie() + "-" + String.format("%06d", order.getBoletaNumero())
                : null;
        return new NotaCreditoEmisionDTO(
                order.getId(),
                serie,
                numero,
                comprobante,
                boletaMod,
                order.getNcTipoNota() != null ? order.getNcTipoNota() : TaxItemCalculator.TIPO_NC_ANULACION_OPERACION,
                order.getNcMotivo(),
                order.getBoletaClienteDni(),
                order.getBoletaClienteNombre(),
                order.getBoletaClienteDireccion(),
                order.getBoletaTotalGravada(),
                order.getBoletaTotalIgv(),
                order.getTotal(),
                order.getNcPdfUrl(),
                order.getNcXmlUrl(),
                order.getNcCdrUrl(),
                order.getNcEnlace(),
                order.getNcHash(),
                order.getNcQr(),
                order.getNcEstado(),
                order.getNcEmitidaAt()
        );
    }
}
