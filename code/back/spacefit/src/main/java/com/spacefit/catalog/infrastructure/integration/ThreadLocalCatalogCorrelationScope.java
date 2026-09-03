package com.spacefit.catalog.infrastructure.integration;

import com.spacefit.catalog.application.port.CatalogCorrelationScope;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

@Component
public final class ThreadLocalCatalogCorrelationScope implements CatalogCorrelationScope {

	private final ThreadLocal<UUID> current = new ThreadLocal<>();

	@Override
	public <T> T withCorrelation(UUID correlationId, Supplier<T> operation) {
		Objects.requireNonNull(correlationId, "Correlation id is required");
		Objects.requireNonNull(operation, "Correlated operation is required");
		UUID previous = current.get();
		current.set(correlationId);
		try {
			return operation.get();
		} finally {
			if (previous == null) {
				current.remove();
			} else {
				current.set(previous);
			}
		}
	}

	@Override
	public Optional<UUID> currentCorrelationId() {
		return Optional.ofNullable(current.get());
	}
}
