package com.ecopizza.identity.domain.patterns.comportamiento;

import com.ecopizza.identity.domain.model.Usuario;

/**
 * Patr\u00f3n Strategy - Define el contrato para estrategias de validaci\u00f3n
 */
public interface UsuarioValidationStrategy {
    boolean validate(Usuario usuario);
    String getErrorMessage();
}
