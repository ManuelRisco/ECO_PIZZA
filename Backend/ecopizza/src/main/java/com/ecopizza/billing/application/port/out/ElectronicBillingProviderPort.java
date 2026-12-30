package com.ecopizza.billing.application.port.out;

import com.ecopizza.billing.domain.model.NubefactSubmissionResult;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.ToIntFunction;

public interface ElectronicBillingProviderPort {

    boolean isConfigured();

    NubefactSubmissionResult emitDocument(
            int tipoComprobante,
            String serie,
            int startNumero,
            String clienteTipoDoc,
            String clienteDoc,
            String clienteNombre,
            String clienteDireccion,
            String fechaEmision,
            BigDecimal totalGravada,
            BigDecimal totalIgv,
            BigDecimal total,
            List<Map<String, Object>> items,
            Integer orderId
    );

    NubefactSubmissionResult emitCreditNote(
            List<String> seriesToTry,
            ToIntFunction<String> nextNumberSupplier,
            boolean isFacturaModificada,
            String boletaSerie,
            int boletaNumero,
            String clienteDoc,
            String clienteNombre,
            String clienteDireccion,
            String fechaEmision,
            BigDecimal totalGravada,
            BigDecimal totalIgv,
            BigDecimal total,
            String motivo,
            List<Map<String, Object>> items,
            Integer orderId
    );

    Optional<byte[]> downloadRemotePdf(String pdfUrl);
}
