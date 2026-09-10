package com.spacefit.catalog.api.common;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Formato padronizado do corpo de resposta HTTP retornado pela API do catálogo
 * quando ocorre um erro, incluindo falhas de validação, conflitos, recursos não
 * encontrados e erros inesperados.
 *
 * @param timestamp instante em que o erro foi processado
 * @param status código de status HTTP retornado (ex.: 400, 404, 409, 500)
 * @param error código curto que identifica a categoria do erro (ex.: "VALIDATION_ERROR")
 * @param message mensagem descritiva do erro, adequada para exibição ou diagnóstico
 * @param path caminho da requisição que originou o erro
 * @param correlationId identificador de correlação da requisição, usado para rastreabilidade
 * @param fieldErrors lista de erros de validação por campo, vazia quando não aplicável
 */
public record ApiErrorResponse(Instant timestamp, int status, String error, String message,
		String path, UUID correlationId, List<FieldErrorResponse> fieldErrors) {

	/** Valida e normaliza os componentes recebidos pelo construtor canônico. */
	public ApiErrorResponse {
		fieldErrors = List.copyOf(fieldErrors);
	}
}
