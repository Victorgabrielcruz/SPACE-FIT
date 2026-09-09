package com.spacefit.storefrontcontent.infrastructure.event;

import com.spacefit.catalog.event.ProductDeletedEvent;
import com.spacefit.storefrontcontent.application.StorefrontProductRemovalService;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

public final class CatalogProductDeletedListener {
	private final StorefrontProductRemovalService removals;

	public CatalogProductDeletedListener(StorefrontProductRemovalService removals) {
		this.removals = removals;
	}

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void removeProductLinks(ProductDeletedEvent event) {
		removals.removeProductLinks(event.productId(), event.actorId(), event.correlationId(), event.deletedAt());
	}
}
