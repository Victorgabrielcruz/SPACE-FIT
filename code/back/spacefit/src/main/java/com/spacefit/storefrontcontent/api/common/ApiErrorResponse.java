package com.spacefit.storefrontcontent.api.common;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Representa a resposta HTTP imutável {@code ApiErrorResponse}, sem expor detalhes internos do domínio. */
public record ApiErrorResponse(Instant timestamp, int status, String error, String message,
		String path, UUID correlationId, List<FieldErrorResponse> fieldErrors) {
	/** Copia defensivamente a lista de erros de campo exposta ao cliente. */
	public ApiErrorResponse { fieldErrors = List.copyOf(fieldErrors); }
}
