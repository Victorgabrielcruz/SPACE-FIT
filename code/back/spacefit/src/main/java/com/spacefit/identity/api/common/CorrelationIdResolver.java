package com.spacefit.identity.api.common;

import com.spacefit.shared.CorrelationContext;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public final class CorrelationIdResolver {

	public static final String HEADER_NAME = "X-Correlation-ID";

	private final CorrelationContext correlations;

	public CorrelationIdResolver(CorrelationContext correlations) {
		this.correlations = correlations;
	}

	public UUID resolve(String value) {
		return correlations.correlationId();
	}
}
