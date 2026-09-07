package com.spacefit.cart;

import com.spacefit.cart.application.CartApplicationService;
import com.spacefit.cart.application.CartConcurrentUpdateException;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
		registry.add("spring.flyway.locations", () -> "classpath:db/migration/cart");
	}

	@MockitoBean CatalogQueryApi catalog;
	@MockitoBean CurrentCustomer currentCustomer;

	@Autowired CartApplicationService carts;
	@Autowired CartCheckoutApi checkout;
	@Autowired JdbcTemplate jdbc;

	@BeforeEach
	void quoteUsingCatalogOwnedPrices() {
		when(catalog.quoteVariants(any())).thenAnswer(invocation -> quote(invocation.getArgument(0)));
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
	void rejectsAStaleCheckoutAndCreatesANewCartAfterConversion() {
		UUID customerId = UUID.randomUUID();
		UUID variantId = UUID.randomUUID();
		carts.addItem(customerId, variantId, 1);
		CartSnapshot stale = checkout.getActiveSnapshot(customerId);

		carts.addItem(customerId, variantId, 1);
		assertThrows(CartConcurrentUpdateException.class,
				() -> checkout.markConverted(stale.cartId(), stale.version(), UUID.randomUUID()));

		CartSnapshot current = checkout.getActiveSnapshot(customerId);
		UUID orderId = UUID.randomUUID();
		checkout.markConverted(current.cartId(), current.version(), orderId);
		checkout.markConverted(current.cartId(), current.version(), orderId);
		var next = carts.getCart(customerId);

		assertNotEquals(current.cartId(), next.id());
		assertEquals(List.of(), next.items());
		assertEquals(orderId, jdbc.queryForObject(
				"select converted_order_id from cart.cart where id = ?", UUID.class, current.cartId()));
		assertEquals(1, count("select count(*) from cart.cart where customer_id = ? and status = 'ACTIVE'",
				customerId));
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
