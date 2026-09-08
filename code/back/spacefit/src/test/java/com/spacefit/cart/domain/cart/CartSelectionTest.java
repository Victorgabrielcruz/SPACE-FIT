package com.spacefit.cart.domain.cart;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CartSelectionTest {

	private static final Instant NOW = Instant.parse("2026-09-08T12:00:00Z");

	@Test
	void splitsSelectedItemsIntoConvertedCartAndCopiesRemainingItemsToSuccessor() {
		Cart cart = cart();
		CartItem selectedA = add(cart, 1, 1);
		CartItem remaining = add(cart, 2, 3);
		CartItem selectedC = add(cart, 3, 2);
		UUID successorCartId = UUID.randomUUID();
		UUID successorItemId = UUID.randomUUID();

		Cart successor = cart.splitAndConvert(List.of(selectedC.id(), selectedA.id()),
				UUID.randomUUID(), successorCartId, List.of(successorItemId), NOW.plusSeconds(10))
				.orElseThrow();

		assertEquals(CartStatus.CONVERTED, cart.status());
		assertEquals(java.util.stream.Stream.of(selectedA.id(), selectedC.id()).sorted().toList(), cart.items().stream()
				.map(CartItem::id).sorted().toList());
		assertEquals(CartStatus.ACTIVE, successor.status());
		assertEquals(cart.customerId(), successor.customerId());
		assertEquals(successorCartId, successor.id());
		assertEquals(successorItemId, successor.items().getFirst().id());
		assertNotEquals(remaining.id(), successor.items().getFirst().id());
		assertEquals(remaining.productVariantId(), successor.items().getFirst().productVariantId());
		assertEquals(remaining.quantity(), successor.items().getFirst().quantity());
	}

	@Test
	void fullSelectionConvertsWithoutCreatingSuccessor() {
		Cart cart = cart();
		CartItem first = add(cart, 1, 1);
		CartItem second = add(cart, 2, 1);

		assertTrue(cart.splitAndConvert(List.of(first.id(), second.id()), UUID.randomUUID(),
				null, List.of(), NOW.plusSeconds(10)).isEmpty());
		assertEquals(2, cart.items().size());
	}

	@Test
	void invalidSelectionsNeverMutateCart() {
		Cart cart = cart();
		CartItem item = add(cart, 1, 1);

		assertThrows(EmptyCartSelectionException.class,
				() -> cart.splitAndConvert(List.of(), UUID.randomUUID(), null, List.of(), NOW));
		assertThrows(DuplicateCartSelectionItemException.class,
				() -> cart.splitAndConvert(List.of(item.id(), item.id()), UUID.randomUUID(),
						null, List.of(), NOW));
		assertThrows(CartSelectionItemNotFoundException.class,
				() -> cart.splitAndConvert(List.of(UUID.randomUUID()), UUID.randomUUID(),
						null, List.of(), NOW));

		assertEquals(CartStatus.ACTIVE, cart.status());
		assertEquals(List.of(item), cart.items());
	}

	@Test
	void convertedRetryRequiresSameOrderAndExactSelection() {
		Cart cart = cart();
		CartItem item = add(cart, 1, 1);
		UUID orderId = UUID.randomUUID();
		cart.splitAndConvert(List.of(item.id()), orderId, null, List.of(), NOW.plusSeconds(10));

		assertTrue(cart.splitAndConvert(List.of(item.id()), orderId, null, List.of(), NOW).isEmpty());
		assertThrows(CartSelectionMismatchException.class,
				() -> cart.splitAndConvert(List.of(UUID.randomUUID()), orderId, null, List.of(), NOW));
		assertThrows(CartAlreadyConvertedException.class,
				() -> cart.splitAndConvert(List.of(item.id()), UUID.randomUUID(), null, List.of(), NOW));
	}

	@Test
	void cartItemHasNoPersistedSelectionState() {
		assertTrue(java.util.Arrays.stream(CartItem.class.getDeclaredFields()).map(Field::getName)
				.noneMatch(name -> name.equals("selected") || name.equals("selectedForCheckout")
						|| name.equals("checked") || name.equals("includeInOrder")));
	}

	private static Cart cart() {
		return Cart.create(UUID.randomUUID(), UUID.randomUUID(), NOW.minusSeconds(20));
	}

	private static CartItem add(Cart cart, int variant, int quantity) {
		return cart.addItem(UUID.randomUUID(), new UUID(0, variant), CartQuantity.of(quantity, 99),
				NOW.minusSeconds(10 - variant));
	}
}
