package com.spacefit.catalog.api.common;

/**
 * Representa um erro de validação associado a um campo específico da requisição,
 * incluído na lista {@code fieldErrors} de {@link ApiErrorResponse}.
 *
 * @param field nome do campo da requisição que falhou na validação
 * @param message mensagem descritiva explicando o motivo da falha de validação
 */
public record FieldErrorResponse(String field, String message) {}
