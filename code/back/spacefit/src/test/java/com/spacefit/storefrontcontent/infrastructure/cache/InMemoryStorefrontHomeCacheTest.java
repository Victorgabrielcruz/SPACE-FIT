package com.spacefit.storefrontcontent.infrastructure.cache;

import com.spacefit.storefrontcontent.application.model.StorefrontHomeView;
import com.spacefit.storefrontcontent.infrastructure.observability.StorefrontContentMetrics;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Documenta os cenários automatizados de {@code InMemoryStorefrontHomeCacheTest}. */
class InMemoryStorefrontHomeCacheTest {
	/** Verifica o comportamento descrito pelo cenário {@code createsStrongEtagSupportsConditionalReadsAndInvalidatesExplicitly}. */
	@Test
	void createsStrongEtagSupportsConditionalReadsAndInvalidatesExplicitly() {
		SimpleMeterRegistry registry = new SimpleMeterRegistry();
		var cache = new InMemoryStorefrontHomeCache(new ObjectMapper(),
				Clock.fixed(Instant.parse("2026-09-08T12:00:00Z"), ZoneOffset.UTC),
				Duration.ofMinutes(1), new StorefrontContentMetrics(registry));
		StorefrontHomeView home = new StorefrontHomeView(Instant.parse("2026-09-08T12:00:00Z"),
				false, List.of(), List.of());

		var entry = cache.put(home);

		assertTrue(entry.etag().matches("\"[a-f0-9]{64}\""));
		assertTrue(entry.matches(entry.etag()));
		assertEquals(home, cache.get().orElseThrow().home());
		cache.invalidate(UUID.randomUUID());
		assertFalse(cache.get().isPresent());
		assertEquals(1.0, registry.get("spacefit.storefront.home.cache").tag("result", "hit").counter().count());
		assertEquals(1.0, registry.get("spacefit.storefront.home.cache").tag("result", "miss").counter().count());
	}
}
