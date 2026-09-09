package com.spacefit.storefrontcontent.api.common;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ApiErrorResponse(Instant timestamp, int status, String error, String message,
		String path, UUID correlationId, List<FieldErrorResponse> fieldErrors) {
	public ApiErrorResponse { fieldErrors = List.copyOf(fieldErrors); }
}
