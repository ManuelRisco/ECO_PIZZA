package com.ecopizza.shared.domain.valueobject;

import com.ecopizza.shared.exception.BadRequestException;

public record DocumentNumber(String value) {

    private static final String DNI_PATTERN = "^\\d{8}$";
    private static final String RUC_PATTERN = "^(10|15|16|17|20)\\d{9}$";

    public DocumentNumber {
        if (value == null || value.isBlank()) {
            throw new BadRequestException("El n\u00famero de documento no puede estar vac\u00edo.");
        }
        value = value.trim();
        if (!value.matches(DNI_PATTERN) && !value.matches(RUC_PATTERN)) {
            throw new BadRequestException("Documento inv\u00e1lido: debe ser un DNI (8 d\u00edgitos) o RUC (11 d\u00edgitos iniciados en 10, 15, 16, 17 o 20).");
        }
    }

    public static DocumentNumber dni(String rawDni) {
        if (rawDni == null || !rawDni.trim().matches(DNI_PATTERN)) {
            throw new BadRequestException("El DNI debe contener exactamente 8 d\u00edgitos num\u00e9ricos.");
        }
        return new DocumentNumber(rawDni.trim());
    }

    public static DocumentNumber ruc(String rawRuc) {
        if (rawRuc == null || !rawRuc.trim().matches(RUC_PATTERN)) {
            throw new BadRequestException("El RUC debe contener exactamente 11 d\u00edgitos num\u00e9ricos v\u00e1lidos (ej. 10... o 20...).");
        }
        return new DocumentNumber(rawRuc.trim());
    }

    public static DocumentNumber of(String rawDocument) {
        return new DocumentNumber(rawDocument);
    }

    public boolean isDni() {
        return value.matches(DNI_PATTERN);
    }

    public boolean isRuc() {
        return value.matches(RUC_PATTERN);
    }
}
