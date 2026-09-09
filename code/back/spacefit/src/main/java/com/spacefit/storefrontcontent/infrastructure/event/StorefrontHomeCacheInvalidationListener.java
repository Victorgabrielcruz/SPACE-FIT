package com.spacefit.storefrontcontent.infrastructure.event;

import com.spacefit.storefrontcontent.application.event.StorefrontHomeContentChanged;
import com.spacefit.storefrontcontent.application.port.StorefrontHomeCache;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Objects;

public final class StorefrontHomeCacheInvalidationListener {

	private final StorefrontHomeCache cache;

	public StorefrontHomeCacheInvalidationListener(StorefrontHomeCache cache) {
		this.cache = Objects.requireNonNull(cache, "Storefront home cache is required");
	}

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void invalidate(StorefrontHomeContentChanged event) {
		cache.invalidate(event.correlationId());
	}
}
