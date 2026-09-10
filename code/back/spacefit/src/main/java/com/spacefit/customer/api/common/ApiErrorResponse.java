package com.spacefit.customer.api.common;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Envelope JSON padrão de erro retornado por todos os endpoints REST do
 * módulo Customer, produzido por {@code CustomerExceptionHandler}.
 *
 * @param timestamp instante em que o erro foi gerado
 * @param status código HTTP numérico do erro
 * @param error código de erro estável (por exemplo, {@code VALIDATION_ERROR})
 * @param message mensagem descritiva do erro, segura para exibição
 * @param path caminho da requisição que originou o erro
 * @param correlationId identificador de correlação da requisição
 * @param fieldErrors lista de erros de campo específicos, vazia quando não aplicável
 */
public record ApiErrorResponse(Instant timestamp, int status, String error, String message,
		String path, UUID correlationId, List<FieldErrorResponse> fieldErrors) {

	/** Garante que a lista de erros de campo seja armazenada como lista imutável. */
	public ApiErrorResponse {
		fieldErrors = List.copyOf(fieldErrors);
	}
}
