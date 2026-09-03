package com.spacefit.catalog.application.port;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/** Propagates a caller-owned correlation id across a synchronous module invocation. */
public interface CatalogCorrelationScope {

	<T> T withCorrelation(UUID correlationId, Supplier<T> operation);

	Optional<UUID> currentCorrelationId();
}
