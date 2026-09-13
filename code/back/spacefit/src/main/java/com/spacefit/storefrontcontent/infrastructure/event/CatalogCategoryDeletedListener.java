package com.spacefit.storefrontcontent.infrastructure.event;

import com.spacefit.catalog.event.CategoryDeletedEvent;
import com.spacefit.storefrontcontent.application.StorefrontProductRemovalService;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Reage ao evento correspondente e mantém as referências ou o cache da vitrine consistentes. */
public final class CatalogCategoryDeletedListener {
	private final StorefrontProductRemovalService removals;

	/** Inicializa o adapter com as dependências técnicas necessárias. */
	public CatalogCategoryDeletedListener(StorefrontProductRemovalService removals) {
		this.removals = removals;
	}

	/** Remove as referências afetadas e retorna a quantidade de registros alterados. */
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void removeCategoryReferences(CategoryDeletedEvent event) {
		removals.removeCategoryReferences(event.categoryId(), event.actorId(), event.correlationId(),
				event.deletedAt());
	}
}
