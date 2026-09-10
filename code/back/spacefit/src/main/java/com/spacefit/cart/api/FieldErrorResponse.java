package com.spacefit.cart.api;

/**
 * Detalhe de validação associado a um campo da requisição.
 *
 * @param field campo inválido
 * @param message motivo da rejeição
 */
public record FieldErrorResponse(String field, String message) {
}
