package com.ecopizza.billing.application.port.in;

import com.ecopizza.billing.application.dto.BoletaEmisionDTO;
import com.ecopizza.billing.application.dto.NotaCreditoEmisionDTO;

public interface ElectronicBillingUseCase {

    BoletaEmisionDTO emitirBoletaParaPedido(Integer orderId, String requestedDni, String requestedNombre);

    BoletaEmisionDTO emitirComprobanteParaPedido(
            Integer orderId,
            Integer requestedTipoComprobante,
            String requestedDocumento,
            String requestedNombre,
            String requestedDireccion,
            Boolean rucVerified
    );

    void registrarSolicitudBoletaPendiente(Integer orderId, String requestedDni, String requestedNombre);

    void registrarSolicitudComprobantePendiente(
            Integer orderId,
            Integer requestedTipoComprobante,
            String requestedDocumento,
            String requestedNombre,
            String requestedDireccion,
            Boolean rucVerified
    );

    byte[] obtenerPdfBoleta(Integer orderId);

    NotaCreditoEmisionDTO emitirNotaCreditoParaPedido(Integer orderId, String motivo);

    byte[] obtenerPdfNotaCredito(Integer orderId);
}
