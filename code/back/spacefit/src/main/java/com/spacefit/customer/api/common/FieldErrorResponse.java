package com.spacefit.customer.api.common;

/**
 * Erro de validação associado a um campo específico de um DTO de requisição,
 * incluído na lista {@code fieldErrors} de {@link ApiErrorResponse}.
 *
 * @param field nome do campo que falhou na validação
 * @param message mensagem descritiva do erro de validação
 */
public record FieldErrorResponse(String field, String message) {
}
