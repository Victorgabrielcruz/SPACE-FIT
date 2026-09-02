package com.spacefit.identity.infrastructure.security;

import com.spacefit.identity.api.common.CorrelationIdResolver;
import com.spacefit.identity.application.port.UuidGenerator;
import com.spacefit.shared.CorrelationContext;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.UUID;

@Component
final class HttpCorrelationContext implements CorrelationContext {

	private final UuidGenerator uuidGenerator;

	HttpCorrelationContext(UuidGenerator uuidGenerator) {
		this.uuidGenerator = uuidGenerator;
	}

	@Override
	public UUID correlationId() {
		ServletRequestAttributes attributes = RequestContextHolder.getRequestAttributes()
				instanceof ServletRequestAttributes servlet ? servlet : null;
		if (attributes == null) {
			throw new IllegalStateException("An HTTP request is required to resolve the correlation id");
		}
		return correlationId(attributes.getRequest());
	}

	UUID correlationId(HttpServletRequest request) {
		Object existing = request.getAttribute(REQUEST_ATTRIBUTE);
		if (existing instanceof UUID correlationId) {
			return correlationId;
		}
		UUID correlationId = parse(request.getHeader(CorrelationIdResolver.HEADER_NAME));
		request.setAttribute(REQUEST_ATTRIBUTE, correlationId);
		return correlationId;
	}

	private UUID parse(String header) {
		if (header != null) {
			try {
				return UUID.fromString(header.trim());
			} catch (IllegalArgumentException ignored) {
				// Invalid external identifiers are replaced and never reflected.
			}
		}
		return uuidGenerator.generate();
	}
}
