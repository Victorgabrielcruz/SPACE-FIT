package com.spacefit.identity.infrastructure.security;

import com.spacefit.identity.api.common.CorrelationIdResolver;
import com.spacefit.identity.application.port.UuidGenerator;
import com.spacefit.shared.CorrelationContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
final class IdentitySecurityErrorWriter {

	private final ObjectMapper objectMapper;
	private final Clock clock;
	private final UuidGenerator uuidGenerator;

	IdentitySecurityErrorWriter(ObjectMapper objectMapper, Clock clock, UuidGenerator uuidGenerator) {
		this.objectMapper = objectMapper;
		this.clock = clock;
		this.uuidGenerator = uuidGenerator;
	}

	void write(HttpServletRequest request, HttpServletResponse response, int status,
			String error, String message) throws IOException {
		UUID correlationId = correlationId(request);
		response.setStatus(status);
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.setCharacterEncoding("UTF-8");
		response.setHeader(CorrelationIdResolver.HEADER_NAME, correlationId.toString());
		response.setHeader("Cache-Control", "no-store");
		objectMapper.writeValue(response.getOutputStream(), Map.of(
				"timestamp", clock.instant().toString(),
				"status", status,
				"error", error,
				"message", message,
				"path", request.getRequestURI(),
				"correlationId", correlationId,
				"fieldErrors", List.of()));
	}

	private UUID correlationId(HttpServletRequest request) {
		Object resolved = request.getAttribute(CorrelationContext.REQUEST_ATTRIBUTE);
		if (resolved instanceof UUID correlationId) {
			return correlationId;
		}
		String header = request.getHeader(CorrelationIdResolver.HEADER_NAME);
		if (header != null) {
			try {
				return UUID.fromString(header.trim());
			} catch (IllegalArgumentException ignored) {
				// Never reflect an invalid external identifier.
			}
		}
		return uuidGenerator.generate();
	}
}
