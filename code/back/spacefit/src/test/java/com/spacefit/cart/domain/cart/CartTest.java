package com.spacefit.cart.domain.cart;

import com.spacefit.cart.domain.DomainValidationException;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CartTest {

	private static final Instant NOW = Instant.parse("2026-09-06T12:00:00Z");
	private static final int LIMIT = 99;

	@Test
	void createsEmptyActiveCartForCustomer() {
		UUID id = UUID.randomUUID();
		UUID customerId = UUID.randomUUID();

		Cart cart = Cart.create(id, customerId, NOW);

		assertEquals(id, cart.id());
		assertEquals(customerId, cart.customerId());
		assertEquals(CartStatus.ACTIVE, cart.status());
		assertNull(cart.convertedOrderId());
		assertEquals(NOW, cart.createdAt());
		assertEquals(NOW, cart.updatedAt());
		assertEquals(0, cart.version());
		assertTrue(cart.items().isEmpty());
	}

	@Test
	void addsItemAndIncrementsSameVariantWithoutDuplicatingLine() {
		Cart cart = cart();
		UUID firstItemId = UUID.randomUUID();
		UUID variantId = UUID.randomUUID();

		CartItem added = cart.addItem(firstItemId, variantId, quantity(2), NOW.plusSeconds(1));
		CartItem incremented = cart.addItem(UUID.randomUUID(), variantId, quantity(3), NOW.plusSeconds(2));

		assertEquals(added, incremented);
		assertEquals(firstItemId, incremented.id());
		assertEquals(5, incremented.quantity().value());
		assertEquals(1, cart.items().size());
		assertEquals(NOW.plusSeconds(2), cart.updatedAt());
	}

	@Test
	void rejectsIncrementBeyondLimitWithoutPartiallyMutatingCart() {
		Cart cart = cart();
		UUID variantId = UUID.randomUUID();
		CartItem item = cart.addItem(UUID.randomUUID(), variantId, quantity(98), NOW.plusSeconds(1));

		assertThrows(InvalidCartQuantityException.class,
				() -> cart.addItem(UUID.randomUUID(), variantId, quantity(2), NOW.plusSeconds(2)));

		assertEquals(98, item.quantity().value());
		assertEquals(NOW.plusSeconds(1), cart.updatedAt());
	}

	@Test
	void changesRemovesAndClearsItemsThroughAggregate() {
		Cart cart = cart();
		CartItem first = cart.addItem(UUID.randomUUID(), UUID.randomUUID(), quantity(1), NOW.plusSeconds(1));
		CartItem second = cart.addItem(UUID.randomUUID(), UUID.randomUUID(), quantity(2), NOW.plusSeconds(2));

		cart.changeQuantity(first.id(), quantity(4), NOW.plusSeconds(3));
		CartItem removed = cart.removeItem(second.id(), NOW.plusSeconds(4));

		assertEquals(second, removed);
		assertEquals(4, cart.item(first.id()).quantity().value());
		assertThrows(CartItemNotFoundException.class, () -> cart.item(second.id()));
		cart.clear(NOW.plusSeconds(5));
		assertTrue(cart.items().isEmpty());
		assertEquals(NOW.plusSeconds(5), cart.updatedAt());
	}

	@Test
	void convertedCartRejectsEveryItemMutation() {
		Cart cart = cart();
		CartItem item = cart.addItem(UUID.randomUUID(), UUID.randomUUID(), quantity(1), NOW.plusSeconds(1));
		cart.convert(UUID.randomUUID(), NOW.plusSeconds(2));

		assertThrows(CartNotActiveException.class,
				() -> cart.addItem(UUID.randomUUID(), UUID.randomUUID(), quantity(1), NOW.plusSeconds(3)));
		assertThrows(CartNotActiveException.class,
				() -> cart.changeQuantity(item.id(), quantity(2), NOW.plusSeconds(3)));
		assertThrows(CartNotActiveException.class,
				() -> cart.removeItem(item.id(), NOW.plusSeconds(3)));
		assertThrows(CartNotActiveException.class, () -> cart.clear(NOW.plusSeconds(3)));
	}

	@Test
	void conversionIsIdempotentOnlyForSameOrder() {
		Cart cart = cart();
		UUID orderId = UUID.randomUUID();
		Instant convertedAt = NOW.plusSeconds(1);

		assertTrue(cart.convert(orderId, convertedAt));
		assertFalse(cart.convert(orderId, NOW.minusSeconds(1)));
		assertEquals(CartStatus.CONVERTED, cart.status());
		assertEquals(orderId, cart.convertedOrderId());
		assertEquals(convertedAt, cart.updatedAt());
		assertThrows(CartAlreadyConvertedException.class,
				() -> cart.convert(UUID.randomUUID(), NOW.plusSeconds(2)));
	}

	@Test
	void restoreProtectsAggregateIdentityStateTimestampsAndUniqueness() {
		UUID cartId = UUID.randomUUID();
		UUID variantId = UUID.randomUUID();
		CartItem item = CartItem.restore(UUID.randomUUID(), cartId, variantId, quantity(1),
				NOW, NOW.plusSeconds(1));

		Cart restored = Cart.restore(cartId, UUID.randomUUID(), CartStatus.ACTIVE, null,
				NOW, NOW.plusSeconds(1), 7, List.of(item));

		assertEquals(7, restored.version());
		assertEquals(List.of(item), restored.items());
		assertThrows(UnsupportedOperationException.class, () -> restored.items().clear());
		assertThrows(DomainValidationException.class, () -> Cart.restore(cartId, UUID.randomUUID(),
				CartStatus.ACTIVE, UUID.randomUUID(), NOW, NOW, 0, List.of()));
		assertThrows(DomainValidationException.class, () -> Cart.restore(cartId, UUID.randomUUID(),
				CartStatus.CONVERTED, null, NOW, NOW, 0, List.of()));
		assertThrows(DomainValidationException.class, () -> Cart.restore(cartId, UUID.randomUUID(),
				CartStatus.ACTIVE, null, NOW, NOW, -1, List.of()));
		assertThrows(DomainValidationException.class, () -> Cart.restore(cartId, UUID.randomUUID(),
				CartStatus.ACTIVE, null, NOW, NOW.plusSeconds(1), 0,
				List.of(item, CartItem.create(UUID.randomUUID(), cartId, variantId, quantity(1), NOW))));
	}

	@Test
	void domainDoesNotStorePriceOrProductSnapshot() {
		List<Class<?>> domainTypes = List.of(Cart.class, CartItem.class, CartQuantity.class);

		assertTrue(domainTypes.stream().flatMap(type -> List.of(type.getDeclaredFields()).stream())
				.map(Field::getType).noneMatch(BigDecimal.class::equals));
		assertTrue(domainTypes.stream().flatMap(type -> List.of(type.getDeclaredFields()).stream())
				.map(Field::getName).noneMatch(name -> name.toLowerCase().contains("price")
						|| name.toLowerCase().contains("productname")
						|| name.toLowerCase().contains("image")));
	}

	@Test
	void rejectsBackwardsMutationTime() {
		Cart cart = cart();
		cart.addItem(UUID.randomUUID(), UUID.randomUUID(), quantity(1), NOW.plusSeconds(2));

		assertThrows(DomainValidationException.class,
				() -> cart.clear(NOW.plusSeconds(1)));
		assertEquals(1, cart.items().size());
	}

	private static Cart cart() {
		return Cart.create(UUID.randomUUID(), UUID.randomUUID(), NOW);
	}

	private static CartQuantity quantity(int value) {
		return CartQuantity.of(value, LIMIT);
	}
}
