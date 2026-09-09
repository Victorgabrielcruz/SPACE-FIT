package com.spacefit.storefrontcontent.infrastructure.event;

import com.spacefit.catalog.event.CategoryDeletedEvent;
import com.spacefit.storefrontcontent.application.StorefrontProductRemovalService;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

public final class CatalogCategoryDeletedListener {
	private final StorefrontProductRemovalService removals;

	public CatalogCategoryDeletedListener(StorefrontProductRemovalService removals) {
		this.removals = removals;
	}

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void removeCategoryReferences(CategoryDeletedEvent event) {
		removals.removeCategoryReferences(event.categoryId(), event.actorId(), event.correlationId(),
				event.deletedAt());
	}
}
