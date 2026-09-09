package com.spacefit.storefrontcontent.infrastructure.event;

import com.spacefit.catalog.event.CategoriesChangedEvent;
import com.spacefit.storefrontcontent.application.port.StorefrontHomeCache;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

public final class CatalogCategoriesChangedListener {
	private final StorefrontHomeCache cache;

	public CatalogCategoriesChangedListener(StorefrontHomeCache cache) {
		this.cache = cache;
	}

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void invalidateStorefrontHome(CategoriesChangedEvent event) {
		cache.invalidate(event.correlationId());
	}
}
