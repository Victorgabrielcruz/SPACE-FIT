package com.spacefit.storefrontcontent.infrastructure.observability;

import com.spacefit.storefrontcontent.application.port.StorefrontContentObservability;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;

import java.time.Duration;

/** Implementa métricas operacionais de composição, cache e armazenamento. */
public final class StorefrontContentMetrics implements StorefrontContentObservability {

	private final MeterRegistry registry;
	private final Counter cacheHits;
	private final Counter cacheMisses;
	private final Counter invalidReferences;

	/** Inicializa o adapter com as dependências técnicas necessárias. */
	public StorefrontContentMetrics(MeterRegistry registry) {
		this.registry = registry;
		cacheHits = Counter.builder("spacefit.storefront.home.cache").tag("result", "hit").register(registry);
		cacheMisses = Counter.builder("spacefit.storefront.home.cache").tag("result", "miss").register(registry);
		invalidReferences = Counter.builder("spacefit.storefront.catalog.reference.invalid").register(registry);
	}

	/** {@inheritDoc} */
	@Override
	public void composition(Duration duration, boolean preview) {
		Timer.builder("spacefit.storefront.home.composition")
				.tag("preview", Boolean.toString(preview)).register(registry).record(duration);
	}

	/** Incrementa o contador de acertos do cache. */
	/** {@inheritDoc} */
	@Override public void invalidCatalogReference() { invalidReferences.increment(); }
	public void cacheHit() { cacheHits.increment(); }
	/** Incrementa o contador de ausências no cache. */
	public void cacheMiss() { cacheMisses.increment(); }

	/** Incrementa a métrica de falha da operação de storage informada. */
	public void storageFailure(String operation) {
		Counter.builder("spacefit.storefront.media.storage.failure")
				.tag("operation", operation).register(registry).increment();
	}
}
