package com.spacefit.cart.infrastructure.persistence;

import com.spacefit.cart.application.CartConcurrentUpdateException;
import com.spacefit.cart.domain.cart.Cart;
import com.spacefit.cart.domain.cart.CartQuantity;
import com.spacefit.cart.domain.cart.CartStatus;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CartPersistenceAdaptersTest {

	private static final Instant NOW = Instant.parse("2026-09-06T12:00:00Z");
	private static final int MAXIMUM_QUANTITY = 99;

	@Test
	void itemMutationLookupIsScopedByCustomerAndItemOwnership() {
		SpringDataCartRepository springData = mock(SpringDataCartRepository.class);
		Cart cart = cart(2);
		UUID itemId = cart.items().getFirst().id();
		when(springData.findByCustomerIdAndStatusAndItemIdForUpdate(
				cart.customerId(), CartStatus.ACTIVE, itemId)).thenReturn(Optional.of(new CartEntity(cart)));

		Cart result = new CartRepositoryAdapter(springData, MAXIMUM_QUANTITY)
				.findActiveByCustomerIdAndItemIdForUpdate(cart.customerId(), itemId).orElseThrow();

		assertEquals(cart.id(), result.id());
		assertEquals(itemId, result.items().getFirst().id());
		verify(springData).findByCustomerIdAndStatusAndItemIdForUpdate(
				cart.customerId(), CartStatus.ACTIVE, itemId);
	}

	@Test
	void optimisticFailureIsTranslatedToCartConflict() {
		SpringDataCartRepository springData = mock(SpringDataCartRepository.class);
		Cart cart = cart(1);
		when(springData.findById(cart.id())).thenThrow(new OptimisticLockingFailureException("stale"));

		assertThrows(CartConcurrentUpdateException.class,
				() -> new CartRepositoryAdapter(springData, MAXIMUM_QUANTITY).save(cart));
	}

	@Test
	void knownUniqueViolationsAreTranslatedAndUnknownIntegrityFailuresArePreserved() {
		UUID cartId = UUID.randomUUID();
		DataIntegrityViolationException activeConflict =
				new DataIntegrityViolationException("uk_cart_active_customer");
		DataIntegrityViolationException unknown = new DataIntegrityViolationException("unrelated_check");

		assertThrows(CartConcurrentUpdateException.class,
				() -> { throw CartConstraintTranslator.translate(cartId, activeConflict); });
		assertSame(unknown, CartConstraintTranslator.translate(cartId, unknown));
	}

	@Test
	void saveSynchronizesExistingAggregateAndReturnsPersistedVersion() {
		SpringDataCartRepository springData = mock(SpringDataCartRepository.class);
		Cart cart = cart(1);
		CartEntity existing = new CartEntity(cart);
		when(springData.findById(cart.id())).thenReturn(Optional.of(existing));
		when(springData.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));

		Cart saved = new CartRepositoryAdapter(springData, MAXIMUM_QUANTITY).save(cart);

		assertEquals(cart.id(), saved.id());
		assertEquals(cart.version(), saved.version());
		verify(springData).saveAndFlush(existing);
	}

	@Test
	void conversionFlushesOriginalBeforeInsertingActiveSuccessor() {
		SpringDataCartRepository springData = mock(SpringDataCartRepository.class);
		Cart converted = cart(1);
		converted.addItem(UUID.randomUUID(), UUID.randomUUID(),
				CartQuantity.of(2, MAXIMUM_QUANTITY), NOW.minusSeconds(4));
		CartEntity existing = new CartEntity(converted);
		UUID selected = converted.items().getFirst().id();
		UUID successorCartId = UUID.randomUUID();
		Cart successor = converted.splitAndConvert(java.util.List.of(selected), UUID.randomUUID(),
				successorCartId, java.util.List.of(UUID.randomUUID()), NOW).orElseThrow();
		when(springData.findById(converted.id())).thenReturn(Optional.of(existing));
		when(springData.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));

		new CartRepositoryAdapter(springData, MAXIMUM_QUANTITY).saveConversion(converted, successor);

		var order = inOrder(springData);
		order.verify(springData).saveAndFlush(existing);
		order.verify(springData).saveAndFlush(org.mockito.ArgumentMatchers.argThat(
				entity -> successorCartId.equals(entity.id())));
	}

	private static Cart cart(int quantity) {
		Cart cart = Cart.create(UUID.randomUUID(), UUID.randomUUID(), NOW.minusSeconds(10));
		cart.addItem(UUID.randomUUID(), UUID.randomUUID(),
				CartQuantity.of(quantity, MAXIMUM_QUANTITY), NOW.minusSeconds(5));
		return cart;
	}
}
