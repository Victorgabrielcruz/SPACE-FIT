package com.spacefit.identity.api.common;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * DTO de resposta padronizado para erros da API do módulo {@code identity}, retornado pelo
 * {@link IdentityExceptionHandler} sempre que uma exceção é tratada.
 *
 * @param timestamp instante em que o erro ocorreu
 * @param status código de status HTTP retornado (ex.: 400, 401, 403, 404, 409, 500)
 * @param error código curto e legível identificando o tipo de erro (ex.: {@code VALIDATION_ERROR})
 * @param message mensagem descritiva do erro, adequada para exibição ou log
 * @param path caminho da requisição HTTP que originou o erro
 * @param correlationId identificador de correlação usado para rastrear a requisição de origem
 * @param fieldErrors lista de erros de validação por campo, vazia quando não aplicável
 */
public record ApiErrorResponse(Instant timestamp, int status, String error, String message,
		String path, UUID correlationId, List<FieldErrorResponse> fieldErrors) {

	/**
	 * Construtor compacto que garante a imutabilidade da lista de erros de campo.
	 */
	public ApiErrorResponse {
		fieldErrors = List.copyOf(fieldErrors);
	}
}
