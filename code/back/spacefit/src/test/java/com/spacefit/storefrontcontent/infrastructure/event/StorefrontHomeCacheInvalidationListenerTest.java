package com.spacefit.storefrontcontent.infrastructure.event;

import com.spacefit.storefrontcontent.application.event.StorefrontHomeContentChanged;
import com.spacefit.storefrontcontent.application.port.StorefrontHomeCache;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.lang.reflect.Method;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/** Documenta os cenários automatizados de {@code StorefrontHomeCacheInvalidationListenerTest}. */
class StorefrontHomeCacheInvalidationListenerTest {

	/** Verifica o comportamento descrito pelo cenário {@code invalidatesCacheForTheEventCorrelationIdOnlyAfterCommit}. */
	@Test
	void invalidatesCacheForTheEventCorrelationIdOnlyAfterCommit() throws NoSuchMethodException {
		StorefrontHomeCache cache = mock(StorefrontHomeCache.class);
		UUID correlationId = UUID.randomUUID();
		StorefrontHomeCacheInvalidationListener listener = new StorefrontHomeCacheInvalidationListener(cache);

		listener.invalidate(new StorefrontHomeContentChanged(correlationId));

		verify(cache).invalidate(correlationId);
		Method method = StorefrontHomeCacheInvalidationListener.class.getMethod(
				"invalidate", StorefrontHomeContentChanged.class);
		TransactionalEventListener annotation = method.getAnnotation(TransactionalEventListener.class);
		assertNotNull(annotation);
		assertEquals(TransactionPhase.AFTER_COMMIT, annotation.phase());
	}
}
