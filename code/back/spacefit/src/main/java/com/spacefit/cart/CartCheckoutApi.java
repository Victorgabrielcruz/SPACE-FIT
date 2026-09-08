package com.spacefit.cart;

import java.util.Collection;
import java.util.UUID;

/** Public synchronous boundary consumed by the future Order module. */
public interface CartCheckoutApi {

	CartSnapshot getCheckoutSnapshot(UUID customerId, Collection<UUID> selectedCartItemIds);

	void convertSelection(UUID customerId, UUID cartId, long expectedVersion, UUID orderId,
			Collection<UUID> selectedCartItemIds);
}
