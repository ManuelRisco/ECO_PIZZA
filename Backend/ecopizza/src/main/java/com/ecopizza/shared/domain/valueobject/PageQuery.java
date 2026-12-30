package com.ecopizza.shared.domain.valueobject;

public record PageQuery(int page, int size) {

    public PageQuery {
        if (page < 0) {
            throw new IllegalArgumentException("El n\u00famero de p\u00e1gina no puede ser negativo.");
        }
        if (size <= 0) {
            throw new IllegalArgumentException("El tama\u00f1o de p\u00e1gina debe ser mayor a cero.");
        }
    }

    public static PageQuery of(int page, int size) {
        return new PageQuery(page, size);
    }
}
