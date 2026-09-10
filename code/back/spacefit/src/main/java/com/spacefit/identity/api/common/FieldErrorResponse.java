package com.spacefit.identity.api.common;

/**
 * DTO de resposta que representa um erro de validação associado a um campo específico do corpo
 * de uma requisição.
 *
 * @param field nome do campo que falhou na validação
 * @param message mensagem descritiva explicando o motivo da falha de validação
 */
public record FieldErrorResponse(String field, String message) {
}
