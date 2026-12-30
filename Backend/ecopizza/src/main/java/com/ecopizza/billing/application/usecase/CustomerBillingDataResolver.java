package com.ecopizza.billing.application.usecase;

import com.ecopizza.billing.application.dto.DniLookupDTO;
import com.ecopizza.billing.application.dto.RucLookupDTO;
import com.ecopizza.billing.application.port.in.IdentityDocumentLookupUseCase;
import com.ecopizza.billing.application.port.out.BillingCustomerPort;
import com.ecopizza.identity.domain.model.Usuario;
import com.ecopizza.ordering.domain.model.Order;
import com.ecopizza.shared.exception.BadRequestException;

import java.util.Locale;

public final class CustomerBillingDataResolver {

    public record ResolvedCustomerBillingData(String doc, String nombre, String direccion) {}

    private CustomerBillingDataResolver() {
    }

    public static int resolveTipoComprobante(Integer requestedTipoComprobante, Order order, String requestedDocumento) {
        if (requestedTipoComprobante != null) {
            return requestedTipoComprobante == TaxItemCalculator.TIPO_COMPROBANTE_FACTURA
                    ? TaxItemCalculator.TIPO_COMPROBANTE_FACTURA
                    : TaxItemCalculator.TIPO_COMPROBANTE_BOLETA;
        }
        if (order != null && order.getBoletaTipoComprobante() != null) {
            return order.getBoletaTipoComprobante() == TaxItemCalculator.TIPO_COMPROBANTE_FACTURA
                    ? TaxItemCalculator.TIPO_COMPROBANTE_FACTURA
                    : TaxItemCalculator.TIPO_COMPROBANTE_BOLETA;
        }
        if (requestedDocumento != null && requestedDocumento.trim().matches("^(10|15|16|17|20)\\d{9}$")) {
            return TaxItemCalculator.TIPO_COMPROBANTE_FACTURA;
        }
        if (order != null && order.getBoletaClienteDni() != null
                && order.getBoletaClienteDni().trim().matches("^(10|15|16|17|20)\\d{9}$")) {
            return TaxItemCalculator.TIPO_COMPROBANTE_FACTURA;
        }
        if (order != null && order.getBoletaSerie() != null
                && order.getBoletaSerie().trim().toUpperCase(Locale.ROOT).startsWith("F")) {
            return TaxItemCalculator.TIPO_COMPROBANTE_FACTURA;
        }
        return TaxItemCalculator.TIPO_COMPROBANTE_BOLETA;
    }

    public static ResolvedCustomerBillingData resolveAndPersistCustomerBillingData(
            Order order,
            Usuario usuario,
            boolean isFactura,
            String requestedDocumento,
            String requestedNombre,
            String requestedDireccion,
            Boolean rucVerified,
            boolean pendingMode,
            BillingCustomerPort customerPort,
            IdentityDocumentLookupUseCase identityLookup) {

        String cleanDoc;
        String cleanNombre;
        String cleanDireccion = firstNonBlank(requestedDireccion, order.getBoletaClienteDireccion());

        if (isFactura) {
            cleanDoc = firstNonBlank(
                    requestedDocumento,
                    order.getBoletaClienteDni(),
                    usuario != null ? usuario.getRuc() : null
            );
            if (cleanDoc != null) {
                cleanDoc = cleanDoc.trim();
            }
            if (cleanDoc == null || !cleanDoc.matches("^(10|15|16|17|20)\\d{9}$")) {
                throw new BadRequestException(pendingMode
                        ? "Para solicitar una Factura Electr\u00f3nica FFF1 se requiere un RUC v\u00e1lido de 11 d\u00edgitos."
                        : "Para emitir una Factura Electr\u00f3nica FFF1 se requiere un RUC v\u00e1lido de 11 d\u00edgitos (ej. 10... o 20...).");
            }

            boolean alreadyVerifiedSameRuc = usuario != null
                    && Boolean.TRUE.equals(usuario.getRucVerified())
                    && cleanDoc.equals(usuario.getRuc());
            if (!alreadyVerifiedSameRuc && Boolean.FALSE.equals(rucVerified)) {
                throw new BadRequestException(pendingMode
                        ? "Debe aceptar que es titular o representante autorizado del RUC y mayor de 18 a\u00f1os para solicitar Factura Electr\u00f3nica."
                        : "Debe aceptar que es titular o representante autorizado del RUC y mayor de 18 a\u00f1os para emitir Factura Electr\u00f3nica.");
            }

            cleanNombre = firstNonBlank(
                    requestedNombre,
                    order.getBoletaClienteNombre(),
                    (usuario != null && cleanDoc.equals(usuario.getRuc())) ? usuario.getRucRazonSocial() : null
            );
            RucLookupDTO rucLookup = null;
            if ((cleanNombre == null || cleanNombre.isBlank() || cleanDireccion == null || cleanDireccion.isBlank())
                    && identityLookup != null) {
                try {
                    rucLookup = identityLookup.consultarRuc(cleanDoc);
                    if (rucLookup != null) {
                        if ((cleanNombre == null || cleanNombre.isBlank())
                                && rucLookup.razonSocial() != null && !rucLookup.razonSocial().isBlank()) {
                            cleanNombre = rucLookup.razonSocial();
                        }
                        if ((cleanDireccion == null || cleanDireccion.isBlank())
                                && rucLookup.direccion() != null && !rucLookup.direccion().isBlank()) {
                            cleanDireccion = rucLookup.direccion();
                        }
                    }
                } catch (Exception ignored) {
                }
            }
            if (cleanDireccion == null || cleanDireccion.isBlank()) {
                if (usuario != null && cleanDoc.equals(usuario.getRuc())
                        && usuario.getRucDireccion() != null && !usuario.getRucDireccion().isBlank()) {
                    cleanDireccion = usuario.getRucDireccion();
                } else {
                    cleanDireccion = resolveOrderShippingAddress(order, customerPort);
                }
            }
            if (cleanNombre == null || cleanNombre.isBlank()) {
                cleanNombre = "EMPRESA RUC " + cleanDoc;
            }
            cleanNombre = cleanNombre.trim().toUpperCase(Locale.ROOT);
            cleanDireccion = cleanDireccion.trim().toUpperCase(Locale.ROOT);

            if (usuario != null && customerPort != null) {
                boolean needsSave = usuario.getRuc() == null
                        || !cleanDoc.equals(usuario.getRuc())
                        || !Boolean.TRUE.equals(usuario.getRucVerified())
                        || (!pendingMode && usuario.getRucRazonSocial() == null && cleanNombre != null);
                if (needsSave) {
                    usuario.setRuc(cleanDoc);
                    usuario.setRucRazonSocial(cleanNombre);
                    if (!"LIMA".equalsIgnoreCase(cleanDireccion)) {
                        usuario.setRucDireccion(cleanDireccion);
                    }
                    usuario.setRucVerified(true);
                    usuario.setAgeVerified(true);
                    customerPort.saveCustomer(usuario);
                }
            }
            if (identityLookup != null && rucLookup == null && !cleanNombre.startsWith("EMPRESA RUC ")) {
                identityLookup.saveRucToCache(new RucLookupDTO(
                        cleanDoc, cleanNombre, cleanDireccion, "ACTIVO", "HABIDO", "", "", "",
                        pendingMode ? "FACTURA_SOLICITUD" : "FACTURA_EMISION"
                ));
            }
        } else {
            cleanDoc = firstNonBlank(
                    requestedDocumento,
                    order.getBoletaClienteDni(),
                    usuario != null ? usuario.getDni() : null
            );
            if (cleanDoc != null) {
                cleanDoc = cleanDoc.trim();
            }
            if (cleanDoc == null || !cleanDoc.matches("^\\d{8}$")) {
                throw new BadRequestException(pendingMode
                        ? "Para solicitar una Boleta de Venta Electr\u00f3nica se requiere un DNI v\u00e1lido de 8 d\u00edgitos."
                        : "Para emitir una Boleta de Venta Electr\u00f3nica se requiere un DNI v\u00e1lido de 8 d\u00edgitos.");
            }

            if (usuario != null && customerPort != null
                    && (usuario.getDni() == null || !cleanDoc.equals(usuario.getDni()))) {
                usuario.setDni(cleanDoc);
                usuario.setAgeVerified(true);
                customerPort.saveCustomer(usuario);
            }

            cleanNombre = firstNonBlank(requestedNombre, order.getBoletaClienteNombre());
            if ((cleanNombre == null || cleanNombre.isBlank()) && identityLookup != null) {
                try {
                    DniLookupDTO ren = identityLookup.consultarDni(cleanDoc);
                    if (ren != null && ren.nombreCompleto() != null && !ren.nombreCompleto().isBlank()) {
                        cleanNombre = ren.nombreCompleto();
                    }
                } catch (Exception ignored) {
                }
            }
            if ((cleanNombre == null || cleanNombre.isBlank()) && usuario != null && usuario.getName() != null) {
                cleanNombre = usuario.getName();
            }
            if (cleanNombre == null || cleanNombre.isBlank()) {
                cleanNombre = "CLIENTE DNI " + cleanDoc;
            }
            cleanNombre = cleanNombre.trim().toUpperCase(Locale.ROOT);
            if (cleanDireccion == null || cleanDireccion.isBlank()) {
                cleanDireccion = resolveOrderShippingAddress(order, customerPort);
            } else {
                cleanDireccion = cleanDireccion.trim().toUpperCase(Locale.ROOT);
            }
        }
        return new ResolvedCustomerBillingData(cleanDoc, cleanNombre, cleanDireccion);
    }

    private static String resolveOrderShippingAddress(Order order, BillingCustomerPort customerPort) {
        if (order == null || order.getAddressId() == null || customerPort == null) {
            return "LIMA";
        }
        return customerPort.findShippingAddressText(order.getAddressId())
                .filter(s -> !s.isBlank())
                .orElse("LIMA");
    }

    private static String firstNonBlank(String... values) {
        if (values == null) return null;
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v.trim();
            }
        }
        return null;
    }
}
