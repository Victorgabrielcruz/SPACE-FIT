package com.spacefit.cart.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Envelope padronizado para falhas expostas pela API do Cart.
 *
 * @param timestamp instante da resposta
 * @param status código HTTP
 * @param error código estável do erro
 * @param message mensagem segura ao consumidor
 * @param path caminho solicitado
 * @param correlationId identificador de correlação para diagnóstico
 * @param fieldErrors erros de campos, quando houver
 */
public record ApiErrorResponse(Instant timestamp, int status, String error, String message,
		String path, UUID correlationId, List<FieldErrorResponse> fieldErrors) {

	/** Faz uma cópia defensiva dos erros de campo. */
	public ApiErrorResponse {
		fieldErrors = List.copyOf(fieldErrors);
	}
}
