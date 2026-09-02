package com.spacefit.identity.api.common;

import com.spacefit.identity.application.port.UuidGenerator;
import com.spacefit.identity.domain.DomainValidationException;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public final class CorrelationIdResolver {

	public static final String HEADER_NAME = "X-Correlation-ID";

	private final UuidGenerator uuidGenerator;

	public CorrelationIdResolver(UuidGenerator uuidGenerator) {
		this.uuidGenerator = uuidGenerator;
	}

	public UUID resolve(String value) {
		if (value == null || value.isBlank()) {
			return uuidGenerator.generate();
		}
		try {
			return UUID.fromString(value.trim());
		} catch (IllegalArgumentException exception) {
			throw new DomainValidationException("Correlation id must be a valid UUID");
		}
	}
}
