package com.ecopizza.billing.infrastructure.out.nubefact;

import com.ecopizza.billing.application.port.out.BillingSequencePort;
import com.ecopizza.billing.application.port.out.FallbackReceiptPdfGeneratorPort;
import com.ecopizza.ordering.application.dto.OrderCompleteDTO;
import com.ecopizza.ordering.domain.model.Order;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Component
public class SimplePdfReceiptGeneratorAdapter implements FallbackReceiptPdfGeneratorPort {

    private static final String DEFAULT_SERIE = "BBB1";
    private static final String DEFAULT_FACTURA_SERIE = "FFF1";
    private static final String DEFAULT_NC_SERIE = "FFF1";
    private static final int TIPO_COMPROBANTE_FACTURA = 1;
    private static final String UNIDAD_MEDIDA_BIEN = "NIU";
    private static final String UNIDAD_MEDIDA_SERVICIO = "ZZ";
    private static final BigDecimal IGV_DIVISOR = new BigDecimal("1.18");

    private final BillingSequencePort billingSequencePort;

    public SimplePdfReceiptGeneratorAdapter(BillingSequencePort billingSequencePort) {
        this.billingSequencePort = billingSequencePort;
    }

    @Override
    public byte[] generateReceiptPdf(Order order) {
        boolean isFactura = Integer.valueOf(TIPO_COMPROBANTE_FACTURA).equals(order.getBoletaTipoComprobante())
                || (order.getBoletaSerie() != null && order.getBoletaSerie().toUpperCase(Locale.ROOT).startsWith("F"));
        String serie = order.getBoletaSerie() != null
                ? order.getBoletaSerie()
                : (isFactura ? DEFAULT_FACTURA_SERIE : DEFAULT_SERIE);
        int num = order.getBoletaNumero() != null ? order.getBoletaNumero() : 1;
        String comprobante = serie + "-" + String.format("%06d", num);
        String dni = order.getBoletaClienteDni() != null ? order.getBoletaClienteDni() : "--------";
        String cliente = sanitizePdfText(order.getBoletaClienteNombre() != null ? order.getBoletaClienteNombre() : "CLIENTE");
        String dir = sanitizePdfText(order.getBoletaClienteDireccion() != null ? order.getBoletaClienteDireccion() : "LIMA");
        String fecha = (order.getBoletaEmitidaAt() != null ? order.getBoletaEmitidaAt() : LocalDateTime.now())
                .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
        BigDecimal gravada = order.getBoletaTotalGravada() != null ? order.getBoletaTotalGravada()
                : (order.getTotal() != null ? order.getTotal().divide(IGV_DIVISOR, 2, RoundingMode.HALF_UP) : BigDecimal.ZERO);
        BigDecimal igv = order.getBoletaTotalIgv() != null ? order.getBoletaTotalIgv()
                : (order.getTotal() != null ? order.getTotal().subtract(gravada) : BigDecimal.ZERO);
        BigDecimal total = order.getTotal() != null ? order.getTotal() : BigDecimal.ZERO;

        List<OrderCompleteDTO.OrderItemCompleteDTO> items = billingSequencePort.loadOrderItemsForReceipt(order.getId());

        StringBuilder stream = new StringBuilder();
        stream.append("BT\n/F1 16 Tf\n50 780 Td\n(ECO PIZZA PERU - ECOPIZZA S.A.C.) Tj\n");
        stream.append("/F1 10 Tf\n0 -16 Td\n(RUC: 20604432597  |  AV. ALAMEDA LOS CEDROS LT. 01 MZ. B09 URB. LOS CEDROS DE VILLA - CHORRILLOS) Tj\n");
        stream.append("/F1 13 Tf\n0 -24 Td\n(")
                .append(isFactura ? "FACTURA ELECTRONICA: " : "BOLETA DE VENTA ELECTRONICA: ")
                .append(comprobante).append(") Tj\n");
        stream.append("/F1 10 Tf\n0 -20 Td\n(Pedido #: ").append(order.getId()).append("   |   Fecha de Emision: ").append(fecha).append(") Tj\n");
        stream.append("0 -15 Td\n(").append(isFactura ? "RUC Cliente: " : "DNI Cliente: ").append(dni).append(") Tj\n");
        stream.append("0 -15 Td\n(").append(isFactura ? "Razon Social: " : "Denominacion: ").append(cliente).append(") Tj\n");
        stream.append("0 -15 Td\n(").append(isFactura ? "Direccion Fiscal: " : "Direccion: ").append(dir).append(") Tj\n");
        stream.append("0 -20 Td\n(--------------------------------------------------------------------------------) Tj\n");
        stream.append("0 -15 Td\n(CANT.   DESCRIPCION                                              TOTAL (S/)) Tj\n");
        stream.append("0 -12 Td\n(--------------------------------------------------------------------------------) Tj\n");

        appendItemsAndTotals(order, items, stream, gravada, igv, total, "TOTAL: S/ %.2f");
        stream.append("0 -24 Td\n(Representacion impresa de la ")
                .append(isFactura ? "Factura Electronica" : "Boleta de Venta Electronica")
                .append(" - SUNAT / NubeFacT) Tj\nET\n");

        return buildSinglePagePdf(stream.toString());
    }

    @Override
    public byte[] generateCreditNotePdf(Order order) {
        String serie = order.getNcSerie() != null ? order.getNcSerie() : DEFAULT_NC_SERIE;
        int num = order.getNcNumero() != null ? order.getNcNumero() : 1;
        String comprobante = serie + "-" + String.format("%06d", num);
        String boletaRef = (order.getBoletaSerie() != null && order.getBoletaNumero() != null)
                ? order.getBoletaSerie() + "-" + String.format("%06d", order.getBoletaNumero())
                : "BBB1-000001";
        boolean isFacturaMod = Integer.valueOf(TIPO_COMPROBANTE_FACTURA).equals(order.getBoletaTipoComprobante())
                || (order.getBoletaSerie() != null && order.getBoletaSerie().toUpperCase(Locale.ROOT).startsWith("F"));
        String docModLabel = isFacturaMod ? "FACTURA ELECTRONICA " : "BOLETA DE VENTA ELECTRONICA ";
        String dni = order.getBoletaClienteDni() != null ? order.getBoletaClienteDni() : "--------";
        String cliente = sanitizePdfText(order.getBoletaClienteNombre() != null ? order.getBoletaClienteNombre() : "CLIENTE");
        String dir = sanitizePdfText(order.getBoletaClienteDireccion() != null ? order.getBoletaClienteDireccion() : "LIMA");
        String motivo = sanitizePdfText(order.getNcMotivo() != null ? order.getNcMotivo() : "ANULACION DE LA OPERACION");
        if (motivo.length() > 75) motivo = motivo.substring(0, 75);
        String fecha = (order.getNcEmitidaAt() != null ? order.getNcEmitidaAt() : LocalDateTime.now())
                .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
        BigDecimal gravada = order.getBoletaTotalGravada() != null ? order.getBoletaTotalGravada()
                : (order.getTotal() != null ? order.getTotal().divide(IGV_DIVISOR, 2, RoundingMode.HALF_UP) : BigDecimal.ZERO);
        BigDecimal igv = order.getBoletaTotalIgv() != null ? order.getBoletaTotalIgv()
                : (order.getTotal() != null ? order.getTotal().subtract(gravada) : BigDecimal.ZERO);
        BigDecimal total = order.getTotal() != null ? order.getTotal() : BigDecimal.ZERO;

        List<OrderCompleteDTO.OrderItemCompleteDTO> items = billingSequencePort.loadOrderItemsForReceipt(order.getId());

        StringBuilder stream = new StringBuilder();
        stream.append("BT\n/F1 16 Tf\n50 780 Td\n(ECO PIZZA PERU - ECOPIZZA S.A.C.) Tj\n");
        stream.append("/F1 10 Tf\n0 -16 Td\n(RUC: 20604432597  |  AV. ALAMEDA LOS CEDROS LT. 01 MZ. B09 URB. LOS CEDROS DE VILLA - CHORRILLOS) Tj\n");
        stream.append("/F1 13 Tf\n0 -24 Td\n(NOTA DE CREDITO ELECTRONICA: ").append(comprobante).append(") Tj\n");
        stream.append("/F1 10 Tf\n0 -18 Td\n(DOC. QUE MODIFICA: ").append(docModLabel).append(boletaRef).append(") Tj\n");
        stream.append("0 -15 Td\n(TIPO NOTA: 01 - ANULACION DE LA OPERACION) Tj\n");
        stream.append("0 -15 Td\n(MOTIVO: ").append(motivo).append(") Tj\n");
        stream.append("0 -15 Td\n(Pedido #: ").append(order.getId()).append("   |   Fecha de Emision: ").append(fecha).append(") Tj\n");
        stream.append("0 -15 Td\n(").append(isFacturaMod ? "RUC Cliente: " : "DNI Cliente: ").append(dni)
                .append(isFacturaMod ? "   |   Razon Social: " : "   |   Denominacion: ").append(cliente).append(") Tj\n");
        stream.append("0 -15 Td\n(Direccion: ").append(dir).append(") Tj\n");
        stream.append("0 -18 Td\n(--------------------------------------------------------------------------------) Tj\n");
        stream.append("0 -15 Td\n(CANT.   DESCRIPCION                                              TOTAL (S/)) Tj\n");
        stream.append("0 -12 Td\n(--------------------------------------------------------------------------------) Tj\n");

        appendItemsAndTotals(order, items, stream, gravada, igv, total, "TOTAL ANULADO: S/ %.2f");
        stream.append("0 -24 Td\n(Representacion impresa de la Nota de Credito Electronica - SUNAT / NubeFacT) Tj\nET\n");

        return buildSinglePagePdf(stream.toString());
    }

    private void appendItemsAndTotals(Order order,
                                      List<OrderCompleteDTO.OrderItemCompleteDTO> items,
                                      StringBuilder stream,
                                      BigDecimal gravada,
                                      BigDecimal igv,
                                      BigDecimal total,
                                      String totalLabelFormat) {
        for (OrderCompleteDTO.OrderItemCompleteDTO item : items) {
            String name = "EXTRA".equalsIgnoreCase(item.getItemType())
                    ? (item.getExtraName() != null ? item.getExtraName() : "EXTRA")
                    : (item.getPizzaName() != null ? item.getPizzaName() : "PIZZA")
                      + (item.getSizeName() != null ? " " + item.getSizeName() : "");
            name = sanitizePdfText(name);
            if (name.length() > 45) name = name.substring(0, 45);
            String line = String.format(Locale.US, "%-7s %-52s S/ %8.2f",
                    item.getQuantity() + " " + UNIDAD_MEDIDA_BIEN, name,
                    item.getLineTotal() != null ? item.getLineTotal() : BigDecimal.ZERO);
            stream.append("0 -15 Td\n(").append(line).append(") Tj\n");
        }
        if (order.getDeliveryFee() != null && order.getDeliveryFee().compareTo(BigDecimal.ZERO) > 0) {
            String line = String.format(Locale.US, "%-7s %-52s S/ %8.2f",
                    "1 " + UNIDAD_MEDIDA_SERVICIO, "SERVICIO DE ENTREGA A DOMICILIO (DELIVERY)", order.getDeliveryFee());
            stream.append("0 -15 Td\n(").append(line).append(") Tj\n");
        }
        stream.append("0 -16 Td\n(--------------------------------------------------------------------------------) Tj\n");
        stream.append(String.format(Locale.US,
                "0 -16 Td\n(OP. GRAVADA: S/ %.2f   |   I.G.V. (18%%): S/ %.2f   |   " + totalLabelFormat + ") Tj\n",
                gravada, igv, total));
    }

    private byte[] buildSinglePagePdf(String streamContent) {
        byte[] contentBytes = streamContent.getBytes(StandardCharsets.ISO_8859_1);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            out.write("%PDF-1.4\n".getBytes(StandardCharsets.ISO_8859_1));
            int obj1 = out.size();
            out.write("1 0 obj << /Type /Catalog /Pages 2 0 R >> endobj\n".getBytes(StandardCharsets.ISO_8859_1));
            int obj2 = out.size();
            out.write("2 0 obj << /Type /Pages /Kids [3 0 R] /Count 1 >> endobj\n".getBytes(StandardCharsets.ISO_8859_1));
            int obj3 = out.size();
            out.write("3 0 obj << /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >> endobj\n".getBytes(StandardCharsets.ISO_8859_1));
            int obj4 = out.size();
            out.write("4 0 obj << /Type /Font /Subtype /Type1 /BaseFont /Courier >> endobj\n".getBytes(StandardCharsets.ISO_8859_1));
            int obj5 = out.size();
            out.write(("5 0 obj << /Length " + contentBytes.length + " >> stream\n").getBytes(StandardCharsets.ISO_8859_1));
            out.write(contentBytes);
            out.write("\nendstream endobj\n".getBytes(StandardCharsets.ISO_8859_1));
            int xrefPos = out.size();
            String xref = String.format(Locale.US,
                    "xref\n0 6\n0000000000 65535 f \n%010d 00000 n \n%010d 00000 n \n%010d 00000 n \n%010d 00000 n \n%010d 00000 n \ntrailer << /Size 6 /Root 1 0 R >>\nstartxref\n%d\n%%%%EOF",
                    obj1, obj2, obj3, obj4, obj5, xrefPos);
            out.write(xref.getBytes(StandardCharsets.ISO_8859_1));
        } catch (Exception ignored) {
        }
        return out.toByteArray();
    }

    private String sanitizePdfText(String text) {
        if (text == null) return "";
        return text.replace("(", "[").replace(")", "]")
                .replace("\u00e1", "a").replace("\u00e9", "e").replace("\u00ed", "i").replace("\u00f3", "o").replace("\u00fa", "u")
                .replace("\u00c1", "A").replace("\u00c9", "E").replace("\u00cd", "I").replace("\u00d3", "O").replace("\u00da", "U")
                .replace("\u00f1", "n").replace("\u00d1", "N");
    }
}
