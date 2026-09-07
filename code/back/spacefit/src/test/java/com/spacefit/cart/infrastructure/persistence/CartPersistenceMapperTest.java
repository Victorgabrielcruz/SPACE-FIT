package com.spacefit.cart.infrastructure.persistence;

import com.spacefit.cart.domain.cart.Cart;
import com.spacefit.cart.domain.cart.CartQuantity;
import com.spacefit.cart.domain.cart.CartStatus;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CartPersistenceMapperTest {

	private static final Instant CREATED_AT = Instant.parse("2026-09-06T12:00:00Z");
	private static final int MAXIMUM_QUANTITY = 99;

	@Test
	void roundTripPreservesAggregateItemsAndOptimisticVersion() {
		UUID cartId = UUID.randomUUID();
		UUID customerId = UUID.randomUUID();
		UUID itemId = UUID.randomUUID();
		UUID variantId = UUID.randomUUID();
		UUID orderId = UUID.randomUUID();
		Cart active = Cart.create(cartId, customerId, CREATED_AT);
		active.addItem(itemId, variantId, CartQuantity.of(3, MAXIMUM_QUANTITY),
				CREATED_AT.plusSeconds(1));
		active.convert(orderId, CREATED_AT.plusSeconds(2));
		Cart source = Cart.restore(cartId, customerId, CartStatus.CONVERTED, orderId,
				CREATED_AT, CREATED_AT.plusSeconds(2), 7, active.items());

		Cart mapped = CartPersistenceMapper.toDomain(new CartEntity(source), MAXIMUM_QUANTITY);

		assertEquals(source.id(), mapped.id());
		assertEquals(source.customerId(), mapped.customerId());
		assertEquals(CartStatus.CONVERTED, mapped.status());
		assertEquals(orderId, mapped.convertedOrderId());
		assertEquals(7, mapped.version());
		assertEquals(itemId, mapped.items().getFirst().id());
		assertEquals(variantId, mapped.items().getFirst().productVariantId());
		assertEquals(3, mapped.items().getFirst().quantity().value());
		assertEquals(MAXIMUM_QUANTITY, mapped.items().getFirst().quantity().limit());
	}
}
