package com.spacefit.storefrontcontent.infrastructure.cache;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import com.spacefit.storefrontcontent.application.model.StorefrontHomeView;
import com.spacefit.storefrontcontent.application.port.StorefrontHomeCache;
import com.spacefit.storefrontcontent.infrastructure.observability.StorefrontContentMetrics;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

/** Implementa em memória o cache da home pública com expiração e ETag. */
public final class InMemoryStorefrontHomeCache implements StorefrontHomeCache {

	private final ObjectMapper objectMapper;
	private final Clock clock;
	private final Duration ttl;
	private final StorefrontContentMetrics metrics;
	private final AtomicReference<Cached> cached = new AtomicReference<>();

	/** Inicializa o adapter com as dependências técnicas necessárias. */
	public InMemoryStorefrontHomeCache(ObjectMapper objectMapper, Clock clock, Duration ttl,
			StorefrontContentMetrics metrics) {
		this.objectMapper = objectMapper;
		this.clock = clock;
		this.ttl = ttl;
		this.metrics = metrics;
	}

	/** {@inheritDoc} */
	@Override
	public Optional<Entry> get() {
		Cached candidate = cached.get();
		if (candidate == null || !candidate.expiresAt().isAfter(clock.instant())) {
			if (candidate != null) cached.compareAndSet(candidate, null);
			metrics.cacheMiss();
			return Optional.empty();
		}
		metrics.cacheHit();
		return Optional.of(candidate.entry());
	}

	/** {@inheritDoc} */
	@Override
	public Entry put(StorefrontHomeView home) {
		Entry entry = new Entry(etag(home), home);
		cached.set(new Cached(entry, clock.instant().plus(ttl)));
		return entry;
	}

	/** {@inheritDoc} */
	@Override
	public void invalidate(UUID correlationId) {
		cached.set(null);
	}

	/** Calcula um ETag determinístico a partir da representação serializada da home. */
	private String etag(StorefrontHomeView home) {
		try {
			byte[] serialized = objectMapper.writeValueAsBytes(home);
			byte[] digest = MessageDigest.getInstance("SHA-256").digest(serialized);
			return "\"" + HexFormat.of().formatHex(digest) + "\"";
		} catch (JacksonException exception) {
			throw new IllegalStateException("Could not serialize storefront home cache entry", exception);
		} catch (NoSuchAlgorithmException impossible) {
			throw new IllegalStateException("SHA-256 is unavailable", impossible);
		}
	}

	/** Representa um valor técnico imutável usado internamente pela infraestrutura. */
	private record Cached(Entry entry, Instant expiresAt) {}
}
