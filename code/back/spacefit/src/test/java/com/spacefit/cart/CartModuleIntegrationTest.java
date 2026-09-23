package com.spacefit.cart;

import com.spacefit.cart.application.CartApplicationService;
import com.spacefit.cart.application.CartConcurrentUpdateException;
import com.spacefit.cart.application.CartOwnershipException;
import com.spacefit.cart.application.port.CartIdGenerator;
import com.spacefit.catalog.CatalogItemRequest;
import com.spacefit.catalog.CatalogQueryApi;
import com.spacefit.catalog.CatalogQuote;
import com.spacefit.shared.CurrentCustomer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Testcontainers(disabledWithoutDocker = true)
@ApplicationModuleTest
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class CartModuleIntegrationTest {

	@Container
	@ServiceConnection
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine")
			.withDatabaseName("spacefit_cart_module_test")
			.withUsername("spacefit")
			.withPassword("spacefit_test");

	@DynamicPropertySource
	static void databaseProperties(DynamicPropertyRegistry registry) {
		registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
		registry.add("spring.flyway.locations",
				() -> "classpath:db/migration/cart,classpath:db/migration/order");
	}

	@MockitoBean CatalogQueryApi catalog;
	@MockitoBean CurrentCustomer currentCustomer;
	@MockitoBean CartIdGenerator ids;

	@Autowired CartApplicationService carts;
	@Autowired CartCheckoutApi checkout;
	@Autowired JdbcTemplate jdbc;
	@Autowired PlatformTransactionManager transactionManager;

	@BeforeEach
	void quoteUsingCatalogOwnedPrices() {
		when(catalog.quoteVariants(any())).thenAnswer(invocation -> quote(invocation.getArgument(0)));
		when(ids.generate()).thenAnswer(invocation -> UUID.randomUUID());
	}

	@Test
	void persistsCartAndQuotesAllCurrentItemsAsOneBatch() {
		UUID customerId = UUID.randomUUID();
		UUID firstVariant = UUID.randomUUID();
		UUID secondVariant = UUID.randomUUID();

		carts.addItem(customerId, firstVariant, 1);
		carts.addItem(customerId, firstVariant, 2);
		var result = carts.addItem(customerId, secondVariant, 2);

		assertEquals(2, result.items().size());
		assertEquals(3, result.items().stream()
				.filter(item -> item.productVariantId().equals(firstVariant))
				.findFirst().orElseThrow().quantity());
		assertEquals(new BigDecimal("50.00"), result.subtotal());
		@SuppressWarnings("unchecked")
		ArgumentCaptor<Collection<CatalogItemRequest>> requests = ArgumentCaptor.forClass(Collection.class);
		verify(catalog, times(3)).quoteVariants(requests.capture());
		assertEquals(2, requests.getAllValues().getLast().size());
		assertEquals(1, count("select count(*) from cart.cart where customer_id = ? and status = 'ACTIVE'",
				customerId));
		assertEquals(2, count("select count(*) from cart.cart_item item join cart.cart cart on cart.id = item.cart_id "
				+ "where cart.customer_id = ?", customerId));
	}

	@Test
	void rejectsAStaleCheckoutAndPreservesUnselectedItemsInImmediateSuccessor() {
		UUID customerId = UUID.randomUUID();
		UUID selectedVariant = UUID.randomUUID();
		UUID remainingVariant = UUID.randomUUID();
		var before = carts.addItem(customerId, selectedVariant, 1);
		before = carts.addItem(customerId, remainingVariant, 3);
		UUID selectedItemId = before.items().stream()
				.filter(item -> item.productVariantId().equals(selectedVariant)).findFirst().orElseThrow().itemId();
		UUID remainingItemId = before.items().stream()
				.filter(item -> item.productVariantId().equals(remainingVariant)).findFirst().orElseThrow().itemId();
		CartSnapshot stale = checkout.getCheckoutSnapshot(customerId, List.of(selectedItemId));

		carts.addItem(customerId, selectedVariant, 1);
		assertThrows(CartConcurrentUpdateException.class,
				() -> checkout.convertSelection(customerId, stale.cartId(), stale.version(),
						UUID.randomUUID(), List.of(selectedItemId)));

		CartSnapshot current = checkout.getCheckoutSnapshot(customerId, List.of(selectedItemId));
		UUID orderId = UUID.randomUUID();
		checkout.convertSelection(customerId, current.cartId(), current.version(), orderId,
				List.of(selectedItemId));
		checkout.convertSelection(customerId, current.cartId(), current.version(), orderId,
				List.of(selectedItemId));
		var next = carts.getCart(customerId);

		assertNotEquals(current.cartId(), next.id());
		assertEquals(1, next.items().size());
		assertEquals(remainingVariant, next.items().getFirst().productVariantId());
		assertEquals(3, next.items().getFirst().quantity());
		assertNotEquals(remainingItemId, next.items().getFirst().itemId());
		assertEquals(orderId, jdbc.queryForObject(
				"select converted_order_id from cart.cart where id = ?", UUID.class, current.cartId()));
		assertEquals(1, count("select count(*) from cart.cart_item where cart_id = ?", current.cartId()));
		assertEquals(1, count("select count(*) from cart.cart where customer_id = ? and status = 'ACTIVE'",
				customerId));
	}

	@Test
	void fullSelectionCreatesNoSuccessorUntilNextGetCreatesOneLazily() {
		UUID customerId = UUID.randomUUID();
		var cart = carts.addItem(customerId, UUID.randomUUID(), 2);
		UUID itemId = cart.items().getFirst().itemId();
		CartSnapshot snapshot = checkout.getCheckoutSnapshot(customerId, List.of(itemId));

		checkout.convertSelection(customerId, snapshot.cartId(), snapshot.version(),
				UUID.randomUUID(), List.of(itemId));
		assertEquals(0, count("select count(*) from cart.cart where customer_id = ? and status = 'ACTIVE'",
				customerId));

		var lazy = carts.getCart(customerId);
		assertTrue(lazy.items().isEmpty());
		assertNotEquals(snapshot.cartId(), lazy.id());
	}

	@Test
	void ownershipFailureDoesNotRevealOrMutateAnotherCustomersCart() {
		UUID owner = UUID.randomUUID();
		UUID attacker = UUID.randomUUID();
		var cart = carts.addItem(owner, UUID.randomUUID(), 1);
		UUID itemId = cart.items().getFirst().itemId();

		assertThrows(CartOwnershipException.class,
				() -> checkout.convertSelection(attacker, cart.id(), cart.version(), UUID.randomUUID(),
						List.of(itemId)));
		assertEquals(1, count("select count(*) from cart.cart where id = ? and status = 'ACTIVE'", cart.id()));
	}

	@Test
	void outerTransactionFailureRollsBackConversionAndSuccessor() {
		UUID customerId = UUID.randomUUID();
		var cart = carts.addItem(customerId, UUID.randomUUID(), 1);
		cart = carts.addItem(customerId, UUID.randomUUID(), 2);
		UUID selected = cart.items().getFirst().itemId();
		CartSnapshot snapshot = checkout.getCheckoutSnapshot(customerId, List.of(selected));

		assertThrows(IllegalStateException.class, () -> new TransactionTemplate(transactionManager)
				.executeWithoutResult(status -> {
					checkout.convertSelection(customerId, snapshot.cartId(), snapshot.version(),
							UUID.randomUUID(), List.of(selected));
					throw new IllegalStateException("force outer rollback");
				}));

		assertEquals(1, count("select count(*) from cart.cart where id = ? and status = 'ACTIVE'",
				snapshot.cartId()));
		assertEquals(1, count("select count(*) from cart.cart where customer_id = ?", customerId));
		assertEquals(2, count("select count(*) from cart.cart_item where cart_id = ?", snapshot.cartId()));
	}

	@Test
	void successorInsertFailureRollsBackOriginalConversion() {
		UUID customerId = UUID.randomUUID();
		var cart = carts.addItem(customerId, UUID.randomUUID(), 1);
		cart = carts.addItem(customerId, UUID.randomUUID(), 2);
		UUID selected = cart.items().getFirst().itemId();
		CartSnapshot snapshot = checkout.getCheckoutSnapshot(customerId, List.of(selected));
		jdbc.execute("""
				create function cart.reject_active_successor() returns trigger language plpgsql as $$
				begin
				  if new.status = 'ACTIVE' then raise exception 'injected successor failure'; end if;
				  return new;
				end $$
				""");
		jdbc.execute("""
				create trigger reject_active_successor before insert on cart.cart
				for each row execute function cart.reject_active_successor()
				""");
		try {
			assertThrows(RuntimeException.class,
					() -> checkout.convertSelection(customerId, snapshot.cartId(), snapshot.version(),
							UUID.randomUUID(), List.of(selected)));
		} finally {
			jdbc.execute("drop trigger reject_active_successor on cart.cart");
			jdbc.execute("drop function cart.reject_active_successor()");
		}

		assertEquals(1, count("select count(*) from cart.cart where id = ? and status = 'ACTIVE'",
				snapshot.cartId()));
		assertEquals(2, count("select count(*) from cart.cart_item where cart_id = ?", snapshot.cartId()));
		assertEquals(1, count("select count(*) from cart.cart where customer_id = ? and status = 'ACTIVE'",
				customerId));
	}

	@Test
	void concurrentSameCommandCreatesExactlyOneSuccessor() throws Exception {
		UUID customerId = UUID.randomUUID();
		var cart = carts.addItem(customerId, UUID.randomUUID(), 1);
		cart = carts.addItem(customerId, UUID.randomUUID(), 2);
		UUID selected = cart.items().getFirst().itemId();
		CartSnapshot snapshot = checkout.getCheckoutSnapshot(customerId, List.of(selected));
		UUID orderId = UUID.randomUUID();
		CountDownLatch ready = new CountDownLatch(2);
		CountDownLatch start = new CountDownLatch(1);

		try (var executor = Executors.newFixedThreadPool(2)) {
			var first = executor.submit(() -> convertAfterBarrier(customerId, snapshot, orderId,
					selected, ready, start));
			var second = executor.submit(() -> convertAfterBarrier(customerId, snapshot, orderId,
					selected, ready, start));
			assertTrue(ready.await(10, TimeUnit.SECONDS));
			start.countDown();
			first.get(20, TimeUnit.SECONDS);
			second.get(20, TimeUnit.SECONDS);
		}

		assertEquals(1, count("select count(*) from cart.cart where customer_id = ? and status = 'ACTIVE'",
				customerId));
		assertEquals(2, count("select count(*) from cart.cart where customer_id = ?", customerId));
	}

	private Void convertAfterBarrier(UUID customerId, CartSnapshot snapshot, UUID orderId,
			UUID selected, CountDownLatch ready, CountDownLatch start) throws InterruptedException {
		ready.countDown();
		if (!start.await(10, TimeUnit.SECONDS)) {
			throw new IllegalStateException("Concurrent conversion barrier timed out");
		}
		checkout.convertSelection(customerId, snapshot.cartId(), snapshot.version(), orderId,
				List.of(selected));
		return null;
	}

	private List<CatalogQuote> quote(Collection<CatalogItemRequest> request) {
		return request.stream().map(item -> new CatalogQuote(UUID.randomUUID(), item.productVariantId(),
				"Produto " + item.productVariantId(), "SKU-" + item.productVariantId(), null,
				new BigDecimal("10.00"), item.quantity(), 100, true)).toList();
	}

	private int count(String sql, Object... arguments) {
		return jdbc.queryForObject(sql, Integer.class, arguments);
	}
}
