package com.ecopizza.shared.domain.valueobject;

import java.util.Locale;

public record EmailAddress(String value) {

    public EmailAddress {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("El correo electr\u00f3nico no puede estar vac\u00edo.");
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        int atIndex = normalized.indexOf('@');
        if (atIndex <= 0 || atIndex >= normalized.length() - 3 || !normalized.substring(atIndex).contains(".")) {
            throw new IllegalArgumentException("Formato de correo electr\u00f3nico inv\u00e1lido: " + normalized);
        }
        value = normalized;
    }

    public static EmailAddress of(String raw) {
        return new EmailAddress(raw);
    }
}
