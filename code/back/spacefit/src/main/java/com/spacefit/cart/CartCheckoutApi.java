package com.spacefit.cart;

import java.util.UUID;

/** Public synchronous boundary consumed by the future Order module. */
public interface CartCheckoutApi {

	CartSnapshot getActiveSnapshot(UUID customerId);

	void markConverted(UUID cartId, long expectedVersion, UUID orderId);
}
