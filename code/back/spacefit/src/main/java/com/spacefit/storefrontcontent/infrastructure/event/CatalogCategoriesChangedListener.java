package com.spacefit.storefrontcontent.infrastructure.event;

import com.spacefit.catalog.event.CategoriesChangedEvent;
import com.spacefit.storefrontcontent.application.port.StorefrontHomeCache;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Reage ao evento correspondente e mantém as referências ou o cache da vitrine consistentes. */
public final class CatalogCategoriesChangedListener {
	private final StorefrontHomeCache cache;

	/** Inicializa o adapter com as dependências técnicas necessárias. */
	public CatalogCategoriesChangedListener(StorefrontHomeCache cache) {
		this.cache = cache;
	}

	/** Executa a operação técnica {@code invalidateStorefrontHome} conforme o contrato do adapter. */
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void invalidateStorefrontHome(CategoriesChangedEvent event) {
		cache.invalidate(event.correlationId());
	}
}
