package com.spacefit.cart.application;

import com.spacefit.cart.CartSnapshot;
import com.spacefit.cart.application.port.CartIdGenerator;
import com.spacefit.cart.application.port.CartRepository;
import com.spacefit.cart.domain.cart.Cart;
import com.spacefit.cart.domain.cart.CartAlreadyConvertedException;
import com.spacefit.cart.domain.cart.CartItem;
import com.spacefit.cart.domain.cart.CartItemNotFoundException;
import com.spacefit.cart.domain.cart.CartQuantity;
import com.spacefit.cart.domain.cart.CartSelectionMismatchException;
import com.spacefit.cart.domain.cart.DuplicateCartSelectionItemException;
import com.spacefit.cart.domain.cart.EmptyCartSelectionException;
import com.spacefit.cart.domain.cart.CartStatus;
import com.spacefit.catalog.CatalogItemRequest;
import com.spacefit.catalog.CatalogItemNotFoundException;
import com.spacefit.catalog.CatalogQueryApi;
import com.spacefit.catalog.CatalogQuote;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CartApplicationServiceTest {

	private static final Instant NOW = Instant.parse("2026-09-07T12:00:00Z");
	private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
	private static final int LIMIT = 99;

	@Test
	void lazilyCreatesEmptyActiveCartWithoutCallingCatalog() {
		Fixtures fixtures = new Fixtures();
		UUID customerId = UUID.randomUUID();
		UUID cartId = UUID.randomUUID();
		when(fixtures.carts.findActiveByCustomerId(customerId)).thenReturn(Optional.empty());
		when(fixtures.ids.generate()).thenReturn(cartId);

		var view = fixtures.service().getCart(customerId);

		assertEquals(cartId, view.id());
		assertEquals(new BigDecimal("0.00"), view.subtotal());
		assertEquals("BRL", view.currency());
		assertTrue(view.items().isEmpty());
		verify(fixtures.carts).save(any(Cart.class));
		verify(fixtures.catalog, never()).quoteVariants(any());
	}

	@Test
	void quotesExistingCartInOneBatchAndCalculatesOfficialSubtotal() {
		Fixtures fixtures = new Fixtures();
		UUID customerId = UUID.randomUUID();
		UUID firstVariant = UUID.randomUUID();
		UUID secondVariant = UUID.randomUUID();
		Cart cart = cart(customerId, firstVariant, 2, secondVariant, 3);
		when(fixtures.carts.findActiveByCustomerId(customerId)).thenReturn(Optional.of(cart));
		when(fixtures.catalog.quoteVariants(any())).thenReturn(List.of(
				quote(firstVariant, 2, "10.25", 8, true),
				quote(secondVariant, 3, "4.50", 3, true)));

		var view = fixtures.service().getCart(customerId);

		assertEquals(new BigDecimal("34.00"), view.subtotal());
		assertEquals(new BigDecimal("20.50"), view.items().getFirst().lineTotal());
		assertEquals(new BigDecimal("13.50"), view.items().getLast().lineTotal());
		ArgumentCaptor<Collection<CatalogItemRequest>> request = collectionCaptor();
		verify(fixtures.catalog).quoteVariants(request.capture());
		assertEquals(2, request.getValue().size());
	}

	@Test
	void addUsesProposedTotalForAvailabilityAndIncrementsWithoutDuplicating() {
		Fixtures fixtures = new Fixtures();
		UUID customerId = UUID.randomUUID();
		UUID variantId = UUID.randomUUID();
		Cart cart = cart(customerId, variantId, 2);
		when(fixtures.carts.findActiveByCustomerIdForUpdate(customerId)).thenReturn(Optional.of(cart));
		when(fixtures.catalog.quoteVariants(any())).thenReturn(List.of(
				quote(variantId, 5, "12.00", 5, true)));

		var view = fixtures.service().addItem(customerId, variantId, 3);

		assertEquals(1, cart.items().size());
		assertEquals(5, cart.items().getFirst().quantity().value());
		assertEquals(new BigDecimal("60.00"), view.subtotal());
		ArgumentCaptor<Collection<CatalogItemRequest>> request = collectionCaptor();
		verify(fixtures.catalog).quoteVariants(request.capture());
		assertEquals(5, request.getValue().iterator().next().quantity());
		verify(fixtures.carts).save(cart);
	}

	@Test
	void rejectsUnavailableAddWithoutSavingOrMutatingCart() {
		Fixtures fixtures = new Fixtures();
		UUID customerId = UUID.randomUUID();
		UUID variantId = UUID.randomUUID();
		Cart cart = cart(customerId, variantId, 2);
		when(fixtures.carts.findActiveByCustomerIdForUpdate(customerId)).thenReturn(Optional.of(cart));
		when(fixtures.catalog.quoteVariants(any())).thenReturn(List.of(
				quote(variantId, 3, "12.00", 2, false)));

		assertThrows(VariantUnavailableForCartException.class,
				() -> fixtures.service().addItem(customerId, variantId, 1));

		assertEquals(2, cart.items().getFirst().quantity().value());
		verify(fixtures.carts, never()).save(any());
	}

	@Test
	void existingInactiveVariantRemainsVisibleWithAdvisoryAvailability() {
		Fixtures fixtures = new Fixtures();
		UUID customerId = UUID.randomUUID();
		UUID variantId = UUID.randomUUID();
		Cart cart = cart(customerId, variantId, 2);
		when(fixtures.carts.findActiveByCustomerId(customerId)).thenReturn(Optional.of(cart));
		when(fixtures.catalog.quoteVariants(any())).thenReturn(List.of(
				quote(variantId, 2, "12.00", 20, false)));

		var view = fixtures.service().getCart(customerId);

		assertEquals(20, view.items().getFirst().availableQuantity());
		assertFalse(view.items().getFirst().sellable());
		assertEquals(new BigDecimal("24.00"), view.subtotal());
	}

	@Test
	void missingVariantAndCatalogFailureNeverMutateTheCart() {
		Fixtures fixtures = new Fixtures();
		UUID customerId = UUID.randomUUID();
		UUID variantId = UUID.randomUUID();
		Cart cart = cart(customerId, variantId, 1);
		when(fixtures.carts.findActiveByCustomerIdForUpdate(customerId)).thenReturn(Optional.of(cart));
		when(fixtures.catalog.quoteVariants(any()))
				.thenThrow(new CatalogItemNotFoundException("Variant not found"))
				.thenThrow(new IllegalStateException("Catalog database unavailable"));

		assertThrows(CatalogItemNotFoundException.class,
				() -> fixtures.service().addItem(customerId, variantId, 1));
		CatalogQuoteUnavailableException unavailable = assertThrows(CatalogQuoteUnavailableException.class,
				() -> fixtures.service().addItem(customerId, variantId, 1));

		assertTrue(unavailable.getCause() instanceof IllegalStateException);
		assertEquals(1, cart.items().getFirst().quantity().value());
		verify(fixtures.carts, never()).save(any());
	}

	@Test
	void rejectsIncompleteOrInconsistentCatalogQuotes() {
		Fixtures fixtures = new Fixtures();
		UUID customerId = UUID.randomUUID();
		UUID variantId = UUID.randomUUID();
		Cart cart = cart(customerId, variantId, 2);
		when(fixtures.carts.findActiveByCustomerId(customerId)).thenReturn(Optional.of(cart));
		CatalogQuote incomplete = new CatalogQuote(null, variantId, "Camiseta", "SKU-1", null,
				new BigDecimal("10.00"), 2, 2, true);
		CatalogQuote wrongQuantity = quote(variantId, 3, "10.00", 3, true);
		CatalogQuote impossibleAvailability = quote(variantId, 2, "10.00", 1, true);
		when(fixtures.catalog.quoteVariants(any()))
				.thenReturn(List.of(incomplete), List.of(wrongQuantity), List.of(impossibleAvailability));

		assertThrows(CatalogQuoteMismatchException.class,
				() -> fixtures.service().getCart(customerId));
		assertThrows(CatalogQuoteMismatchException.class,
				() -> fixtures.service().getCart(customerId));
		assertThrows(CatalogQuoteMismatchException.class,
				() -> fixtures.service().getCart(customerId));
	}

	@Test
	void rejectsMissingIdentifiersAndQuantityAboveConfiguredLimitBeforeDependencies() {
		Fixtures fixtures = new Fixtures();
		UUID customerId = UUID.randomUUID();

		assertThrows(com.spacefit.cart.domain.DomainValidationException.class,
				() -> fixtures.service().getCart(null));
		assertThrows(com.spacefit.cart.domain.DomainValidationException.class,
				() -> fixtures.service().addItem(customerId, null, 1));
		assertThrows(com.spacefit.cart.domain.cart.InvalidCartQuantityException.class,
				() -> fixtures.service().addItem(customerId, UUID.randomUUID(), LIMIT + 1));

		verify(fixtures.carts, never()).findActiveByCustomerIdForUpdate(any());
		verify(fixtures.catalog, never()).quoteVariants(any());
	}

	@Test
	void changeValidatesOwnershipQuotesBatchAndPersists() {
		Fixtures fixtures = new Fixtures();
		UUID customerId = UUID.randomUUID();
		UUID variantId = UUID.randomUUID();
		Cart cart = cart(customerId, variantId, 1);
		CartItem item = cart.items().getFirst();
		when(fixtures.carts.findActiveByCustomerIdAndItemIdForUpdate(customerId, item.id()))
				.thenReturn(Optional.of(cart));
		when(fixtures.catalog.quoteVariants(any())).thenReturn(List.of(
				quote(variantId, 4, "7.50", 10, true)));

		var view = fixtures.service().changeItemQuantity(customerId, item.id(), 4);

		assertEquals(4, item.quantity().value());
		assertEquals(new BigDecimal("30.00"), view.subtotal());
		assertThrows(CartItemNotFoundException.class,
				() -> fixtures.service().changeItemQuantity(customerId, UUID.randomUUID(), 1));
		verify(fixtures.carts).save(cart);
	}

	@Test
	void removeAndClearOperateOnlyOnCustomersActiveCart() {
		Fixtures fixtures = new Fixtures();
		UUID customerId = UUID.randomUUID();
		Cart cart = cart(customerId, UUID.randomUUID(), 1, UUID.randomUUID(), 2);
		when(fixtures.carts.findActiveByCustomerIdAndItemIdForUpdate(customerId,
				cart.items().getFirst().id())).thenReturn(Optional.of(cart));
		when(fixtures.carts.findActiveByCustomerIdForUpdate(customerId)).thenReturn(Optional.of(cart));

		fixtures.service().removeItem(customerId, cart.items().getFirst().id());
		assertEquals(1, cart.items().size());
		fixtures.service().clear(customerId);
		assertTrue(cart.items().isEmpty());
		verify(fixtures.carts, org.mockito.Mockito.times(2)).save(cart);
	}

	@Test
	void foreignItemIsHiddenAsNotFoundAndNeverMutated() {
		Fixtures fixtures = new Fixtures();
		UUID customerA = UUID.randomUUID();
		UUID customerB = UUID.randomUUID();
		Cart cartB = cart(customerB, UUID.randomUUID(), 1);
		UUID foreignItemId = cartB.items().getFirst().id();
		when(fixtures.carts.findActiveByCustomerIdAndItemIdForUpdate(customerA, foreignItemId))
				.thenReturn(Optional.empty());

		assertThrows(CartItemNotFoundException.class,
				() -> fixtures.service().changeItemQuantity(customerA, foreignItemId, 2));
		assertThrows(CartItemNotFoundException.class,
				() -> fixtures.service().removeItem(customerA, foreignItemId));

		assertEquals(1, cartB.items().getFirst().quantity().value());
		verify(fixtures.carts, never()).save(any());
	}

	@Test
	void checkoutSnapshotContainsOnlyIdsQuantitiesAndVersionWithoutCatalogCall() {
		Fixtures fixtures = new Fixtures();
		UUID customerId = UUID.randomUUID();
		UUID variantId = UUID.randomUUID();
		Cart cart = cart(customerId, variantId, 2);
		when(fixtures.carts.findActiveByCustomerId(customerId)).thenReturn(Optional.of(cart));

		UUID itemId = cart.items().getFirst().id();
		CartSnapshot snapshot = fixtures.service().getCheckoutSnapshot(customerId, List.of(itemId));

		assertEquals(cart.id(), snapshot.cartId());
		assertEquals(customerId, snapshot.customerId());
		assertEquals(itemId, snapshot.items().getFirst().cartItemId());
		assertEquals(variantId, snapshot.items().getFirst().productVariantId());
		assertEquals(2, snapshot.items().getFirst().quantity());
		verify(fixtures.catalog, never()).quoteVariants(any());
	}

	@Test
	void checkoutSnapshotReturnsOnlyRequestedItemsInDeterministicItemIdOrder() {
		Fixtures fixtures = new Fixtures();
		UUID customerId = UUID.randomUUID();
		Cart cart = cart(customerId, UUID.randomUUID(), 1, UUID.randomUUID(), 2,
				UUID.randomUUID(), 3);
		List<UUID> selected = cart.items().stream().map(CartItem::id).sorted().toList();
		UUID omitted = selected.get(1);
		List<UUID> expected = List.of(selected.get(0), selected.get(2));
		when(fixtures.carts.findActiveByCustomerId(customerId)).thenReturn(Optional.of(cart));

		CartSnapshot snapshot = fixtures.service().getCheckoutSnapshot(customerId,
				List.of(expected.get(1), expected.get(0)));

		assertEquals(expected, snapshot.items().stream().map(item -> item.cartItemId()).toList());
		assertFalse(snapshot.items().stream().anyMatch(item -> item.cartItemId().equals(omitted)));
		assertEquals(3, cart.items().size());
		verify(fixtures.catalog, never()).quoteVariants(any());
	}

	@Test
	void conversionChecksExpectedVersionButSameOrderRetryIsIdempotent() {
		Fixtures fixtures = new Fixtures();
		UUID customerId = UUID.randomUUID();
		UUID orderId = UUID.randomUUID();
		UUID cartId = UUID.randomUUID();
		UUID itemId = UUID.randomUUID();
		CartItem item = CartItem.create(itemId, cartId, UUID.randomUUID(),
				CartQuantity.of(1, LIMIT), NOW.minusSeconds(1));
		Cart active = Cart.restore(cartId, customerId, CartStatus.ACTIVE, null,
				NOW.minusSeconds(1), NOW.minusSeconds(1), 4, List.of(item));
		when(fixtures.carts.findByIdAndCustomerIdForUpdate(active.id(), customerId))
				.thenReturn(Optional.of(active));

		assertThrows(CartConcurrentUpdateException.class,
				() -> fixtures.service().convertSelection(customerId, active.id(), 3, orderId,
						List.of(itemId)));
		fixtures.service().convertSelection(customerId, active.id(), 4, orderId, List.of(itemId));

		assertEquals(CartStatus.CONVERTED, active.status());
		verify(fixtures.carts).saveConversion(active, null);

		Cart converted = Cart.restore(active.id(), customerId, CartStatus.CONVERTED, orderId,
				NOW.minusSeconds(1), NOW, 5, List.of(item));
		when(fixtures.carts.findByIdAndCustomerIdForUpdate(active.id(), customerId))
				.thenReturn(Optional.of(converted));
		fixtures.service().convertSelection(customerId, active.id(), 4, orderId, List.of(itemId));
		assertThrows(CartSelectionMismatchException.class,
				() -> fixtures.service().convertSelection(customerId, active.id(), 5, orderId,
						List.of(UUID.randomUUID())));
		assertThrows(CartAlreadyConvertedException.class,
				() -> fixtures.service().convertSelection(customerId, active.id(), 5,
						UUID.randomUUID(), List.of(itemId)));
	}

	@Test
	void snapshotRejectsEmptyDuplicateAndMissingSelectionsWithoutCatalogOrMutation() {
		Fixtures fixtures = new Fixtures();
		UUID customerId = UUID.randomUUID();
		Cart cart = cart(customerId, UUID.randomUUID(), 2);
		UUID itemId = cart.items().getFirst().id();
		when(fixtures.carts.findActiveByCustomerId(customerId)).thenReturn(Optional.of(cart));

		assertThrows(EmptyCartSelectionException.class,
				() -> fixtures.service().getCheckoutSnapshot(customerId, List.of()));
		assertThrows(DuplicateCartSelectionItemException.class,
				() -> fixtures.service().getCheckoutSnapshot(customerId, List.of(itemId, itemId)));
		assertThrows(com.spacefit.cart.domain.cart.CartSelectionItemNotFoundException.class,
				() -> fixtures.service().getCheckoutSnapshot(customerId, List.of(UUID.randomUUID())));

		assertEquals(1, cart.items().size());
		verify(fixtures.catalog, never()).quoteVariants(any());
		verify(fixtures.carts, never()).save(any());
	}

	@Test
	void partialConversionBuildsSuccessorWithNewIdsAndPreservedVariantQuantities() {
		Fixtures fixtures = new Fixtures();
		UUID customerId = UUID.randomUUID();
		UUID selectedVariant = UUID.randomUUID();
		UUID remainingVariant = UUID.randomUUID();
		Cart cart = cart(customerId, selectedVariant, 1, remainingVariant, 4);
		CartItem selected = cart.items().stream()
				.filter(item -> item.productVariantId().equals(selectedVariant)).findFirst().orElseThrow();
		CartItem remaining = cart.items().stream()
				.filter(item -> item.productVariantId().equals(remainingVariant)).findFirst().orElseThrow();
		UUID successorCartId = UUID.randomUUID();
		UUID successorItemId = UUID.randomUUID();
		when(fixtures.carts.findByIdAndCustomerIdForUpdate(cart.id(), customerId))
				.thenReturn(Optional.of(cart));
		when(fixtures.ids.generate()).thenReturn(successorCartId, successorItemId);

		fixtures.service().convertSelection(customerId, cart.id(), cart.version(), UUID.randomUUID(),
				List.of(selected.id()));

		ArgumentCaptor<Cart> successor = ArgumentCaptor.forClass(Cart.class);
		verify(fixtures.carts).saveConversion(org.mockito.ArgumentMatchers.same(cart), successor.capture());
		assertEquals(List.of(selected.id()), cart.items().stream().map(CartItem::id).toList());
		assertEquals(CartStatus.ACTIVE, successor.getValue().status());
		assertEquals(customerId, successor.getValue().customerId());
		assertEquals(successorCartId, successor.getValue().id());
		assertEquals(successorItemId, successor.getValue().items().getFirst().id());
		assertFalse(successorItemId.equals(remaining.id()));
		assertEquals(remainingVariant, successor.getValue().items().getFirst().productVariantId());
		assertEquals(4, successor.getValue().items().getFirst().quantity().value());
		verify(fixtures.catalog, never()).quoteVariants(any());
	}

	@Test
	void nextGetAfterConversionCreatesANewActiveCart() {
		Fixtures fixtures = new Fixtures();
		UUID customerId = UUID.randomUUID();
		UUID newCartId = UUID.randomUUID();
		when(fixtures.carts.findActiveByCustomerId(customerId)).thenReturn(Optional.empty());
		when(fixtures.ids.generate()).thenReturn(newCartId);

		var view = fixtures.service().getCart(customerId);

		assertEquals(newCartId, view.id());
		assertTrue(view.items().isEmpty());
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static ArgumentCaptor<Collection<CatalogItemRequest>> collectionCaptor() {
		return (ArgumentCaptor) ArgumentCaptor.forClass(Collection.class);
	}

	private static Cart cart(UUID customerId, Object... variantsAndQuantities) {
		Cart cart = Cart.create(UUID.randomUUID(), customerId, NOW.minusSeconds(10));
		for (int index = 0; index < variantsAndQuantities.length; index += 2) {
			UUID variantId = (UUID) variantsAndQuantities[index];
			int quantity = (int) variantsAndQuantities[index + 1];
			cart.addItem(UUID.randomUUID(), variantId, CartQuantity.of(quantity, LIMIT),
					NOW.minusSeconds(5));
		}
		return cart;
	}

	private static CatalogQuote quote(UUID variantId, long requestedQuantity, String price,
			long availableQuantity, boolean sellable) {
		return new CatalogQuote(UUID.randomUUID(), variantId, "Camiseta", "SKU-1", null,
				new BigDecimal(price), requestedQuantity, availableQuantity, sellable);
	}

	private static final class Fixtures {
		private final CartRepository carts = mock(CartRepository.class);
		private final CartIdGenerator ids = mock(CartIdGenerator.class);
		private final CatalogQueryApi catalog = mock(CatalogQueryApi.class);

		private Fixtures() {
			when(carts.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
		}

		private CartApplicationService service() {
			return new CartApplicationService(carts, ids, catalog, CLOCK, LIMIT);
		}
	}
}
