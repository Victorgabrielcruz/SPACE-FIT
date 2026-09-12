package com.spacefit.storefrontcontent.infrastructure.event;

import com.spacefit.storefrontcontent.application.event.StorefrontHomeContentChanged;
import com.spacefit.storefrontcontent.application.port.StorefrontHomeCache;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Objects;

/** Reage ao evento correspondente e mantém as referências ou o cache da vitrine consistentes. */
public final class StorefrontHomeCacheInvalidationListener {

	private final StorefrontHomeCache cache;

	/** Inicializa o adapter com as dependências técnicas necessárias. */
	public StorefrontHomeCacheInvalidationListener(StorefrontHomeCache cache) {
		this.cache = Objects.requireNonNull(cache, "Storefront home cache is required");
	}

	/** Descarta a entrada atual do cache. */
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void invalidate(StorefrontHomeContentChanged event) {
		cache.invalidate(event.correlationId());
	}
}
