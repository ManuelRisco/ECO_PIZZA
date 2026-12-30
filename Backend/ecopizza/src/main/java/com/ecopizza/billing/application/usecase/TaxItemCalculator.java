package com.ecopizza.billing.application.usecase;

import com.ecopizza.billing.domain.model.ReceiptLineItem;
import com.ecopizza.ordering.application.dto.OrderCompleteDTO;
import com.ecopizza.ordering.domain.model.Order;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class TaxItemCalculator {

    public static final int TIPO_COMPROBANTE_FACTURA = 1;
    public static final int TIPO_COMPROBANTE_BOLETA = 2;
    public static final int TIPO_NC_ANULACION_OPERACION = 1;
    private static final String UNIDAD_MEDIDA_BIEN = "NIU";
    private static final String UNIDAD_MEDIDA_SERVICIO = "ZZ";
    private static final BigDecimal IGV_DIVISOR = new BigDecimal("1.18");

    public record BuiltTaxItems(List<Map<String, Object>> items, BigDecimal totalGravada, BigDecimal totalIgv, BigDecimal finalTotal) {}

    private TaxItemCalculator() {
    }

    public static BuiltTaxItems buildNubefactTaxItems(Order order,
                                                      List<OrderCompleteDTO.OrderItemCompleteDTO> orderItems,
                                                      String emptyFallbackDescription) {
        List<Map<String, Object>> nubefactItems = new ArrayList<>();
        BigDecimal targetTotal = order.getTotal() != null && order.getTotal().compareTo(BigDecimal.ZERO) > 0
                ? order.getTotal().setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        BigDecimal rawLinesSum = BigDecimal.ZERO;
        for (OrderCompleteDTO.OrderItemCompleteDTO item : orderItems) {
            BigDecimal lt = item.getLineTotal() != null ? item.getLineTotal() : BigDecimal.ZERO;
            rawLinesSum = rawLinesSum.add(lt);
        }
        BigDecimal deliveryFee = order.getDeliveryFee() != null ? order.getDeliveryFee() : BigDecimal.ZERO;
        if (deliveryFee.compareTo(BigDecimal.ZERO) > 0) {
            rawLinesSum = rawLinesSum.add(deliveryFee);
        }
        if (targetTotal.compareTo(BigDecimal.ZERO) <= 0) {
            targetTotal = rawLinesSum.setScale(2, RoundingMode.HALF_UP);
        }

        List<ReceiptLineItem> rawLines = buildRawLines(orderItems, deliveryFee, emptyFallbackDescription, targetTotal);

        BigDecimal accumulatedTotal = BigDecimal.ZERO;
        BigDecimal totalGravada = BigDecimal.ZERO;
        BigDecimal totalIgv = BigDecimal.ZERO;

        for (int i = 0; i < rawLines.size(); i++) {
            ReceiptLineItem rl = rawLines.get(i);
            BigDecimal lineFinalTotal;
            if (i == rawLines.size() - 1) {
                lineFinalTotal = targetTotal.subtract(accumulatedTotal).setScale(2, RoundingMode.HALF_UP);
            } else if (rawLinesSum.compareTo(BigDecimal.ZERO) > 0) {
                lineFinalTotal = rl.rawLineTotal()
                        .multiply(targetTotal)
                        .divide(rawLinesSum, 2, RoundingMode.HALF_UP);
            } else {
                lineFinalTotal = rl.rawLineTotal().setScale(2, RoundingMode.HALF_UP);
            }
            if (lineFinalTotal.compareTo(new BigDecimal("0.01")) < 0) {
                lineFinalTotal = new BigDecimal("0.01");
            }
            accumulatedTotal = accumulatedTotal.add(lineFinalTotal);

            int qty = rl.cantidad();
            String descripcion = rl.descripcion();
            BigDecimal unitPriceCheck = lineFinalTotal.divide(BigDecimal.valueOf(qty), 2, RoundingMode.HALF_UP);
            if (qty > 1 && unitPriceCheck.multiply(BigDecimal.valueOf(qty)).compareTo(lineFinalTotal) != 0) {
                descripcion = qty + "X " + descripcion;
                qty = 1;
            }

            BigDecimal lineSubtotal = lineFinalTotal.divide(IGV_DIVISOR, 2, RoundingMode.HALF_UP);
            BigDecimal lineIgv = lineFinalTotal.subtract(lineSubtotal).setScale(2, RoundingMode.HALF_UP);
            BigDecimal precioUnitario = lineFinalTotal.divide(BigDecimal.valueOf(qty), 6, RoundingMode.HALF_UP).stripTrailingZeros();
            BigDecimal valorUnitario = lineSubtotal.divide(BigDecimal.valueOf(qty), 6, RoundingMode.HALF_UP).stripTrailingZeros();

            totalGravada = totalGravada.add(lineSubtotal);
            totalIgv = totalIgv.add(lineIgv);

            Map<String, Object> itemMap = new LinkedHashMap<>();
            itemMap.put("unidad_de_medida", rl.unidadMedida());
            itemMap.put("codigo", rl.codigo());
            itemMap.put("descripcion", descripcion);
            itemMap.put("cantidad", qty);
            itemMap.put("valor_unitario", new BigDecimal(valorUnitario.toPlainString()));
            itemMap.put("precio_unitario", new BigDecimal(precioUnitario.toPlainString()));
            itemMap.put("subtotal", lineSubtotal);
            itemMap.put("tipo_de_igv", 1);
            itemMap.put("igv", lineIgv);
            itemMap.put("total", lineFinalTotal);
            itemMap.put("anticipo_regularizacion", false);
            nubefactItems.add(itemMap);
        }

        BigDecimal finalTotal = totalGravada.add(totalIgv).setScale(2, RoundingMode.HALF_UP);
        return new BuiltTaxItems(nubefactItems, totalGravada, totalIgv, finalTotal);
    }

    private static List<ReceiptLineItem> buildRawLines(List<OrderCompleteDTO.OrderItemCompleteDTO> orderItems,
                                                       BigDecimal deliveryFee,
                                                       String emptyFallbackDescription,
                                                       BigDecimal targetTotal) {
        List<ReceiptLineItem> rawLines = new ArrayList<>();
        int pzCounter = 1;
        int exCounter = 1;
        for (OrderCompleteDTO.OrderItemCompleteDTO item : orderItems) {
            boolean isExtra = "EXTRA".equalsIgnoreCase(item.getItemType());
            String codigo;
            String descripcion;
            if (isExtra) {
                int codeId = item.getExtraId() != null ? item.getExtraId() : exCounter;
                codigo = String.format("EX%03d", codeId);
                descripcion = (item.getExtraName() != null ? item.getExtraName() : "COMPLEMENTO").toUpperCase(Locale.ROOT);
                exCounter++;
            } else {
                int codeId = item.getPizzaId() != null ? item.getPizzaId() : pzCounter;
                codigo = String.format("PZ%03d", codeId);
                StringBuilder sb = new StringBuilder();
                String pName = item.getPizzaName() != null ? item.getPizzaName().trim() : "PIZZA";
                if (!pName.toUpperCase(Locale.ROOT).startsWith("PIZZA")) {
                    sb.append("PIZZA ");
                }
                sb.append(pName.toUpperCase(Locale.ROOT));
                if (item.getSizeName() != null && !item.getSizeName().isBlank()) {
                    sb.append(" ").append(item.getSizeName().trim().toUpperCase(Locale.ROOT));
                }
                if (item.getExtras() != null && !item.getExtras().isEmpty()) {
                    sb.append(" (+ ").append(String.join(", ", item.getExtras()).toUpperCase(Locale.ROOT)).append(")");
                }
                descripcion = sb.toString().trim();
                pzCounter++;
            }
            int qty = (item.getQuantity() != null && item.getQuantity() > 0) ? item.getQuantity() : 1;
            BigDecimal lineTot = item.getLineTotal() != null ? item.getLineTotal() : BigDecimal.ZERO;
            if (lineTot.compareTo(BigDecimal.ZERO) > 0) {
                rawLines.add(new ReceiptLineItem(UNIDAD_MEDIDA_BIEN, codigo, descripcion, qty, lineTot));
            }
        }
        if (deliveryFee.compareTo(BigDecimal.ZERO) > 0) {
            rawLines.add(new ReceiptLineItem(UNIDAD_MEDIDA_SERVICIO, "DLV001", "SERVICIO DE ENTREGA A DOMICILIO (DELIVERY)", 1, deliveryFee));
        }
        if (rawLines.isEmpty() && emptyFallbackDescription != null && targetTotal.compareTo(BigDecimal.ZERO) > 0) {
            rawLines.add(new ReceiptLineItem(UNIDAD_MEDIDA_BIEN, "PED001", emptyFallbackDescription, 1, targetTotal));
        }
        return rawLines;
    }
}
