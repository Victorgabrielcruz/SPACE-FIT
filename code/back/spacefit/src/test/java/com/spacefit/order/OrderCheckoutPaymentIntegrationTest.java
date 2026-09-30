package com.spacefit.order;

import com.spacefit.cart.application.CartApplicationService;
import com.spacefit.cart.CartSnapshot;
import com.spacefit.cart.CartSnapshotItem;
import com.spacefit.catalog.application.CatalogModuleApi;
import com.spacefit.catalog.CatalogItemRequest;
import com.spacefit.catalog.CatalogOrderQuote;
import com.spacefit.catalog.CatalogReservationResult;
import com.spacefit.customer.AddressSnapshot;
import com.spacefit.customer.CustomerCheckoutView;
import com.spacefit.customer.application.CustomerQueryService;
import com.spacefit.order.application.port.CheckoutOrderStore;
import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.PaymentStatus;
import com.spacefit.payment.application.port.PaymentEventPublisher;
import com.spacefit.payment.application.port.PaymentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = {"spring.docker.compose.enabled=false",
		"spacefit.messaging.dispatch-interval=1h", "spacefit.order.delivery-fee=7.50"})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class OrderCheckoutPaymentIntegrationTest {
	@Container
	@ServiceConnection
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine")
			.withDatabaseName("spacefit_order_checkout_test")
			.withUsername("spacefit")
			.withPassword("spacefit_test");

	@Autowired OrderCheckoutApi checkout;
	@Autowired PaymentRepository payments;
	@Autowired CheckoutOrderStore orders;
	@Autowired JdbcTemplate jdbc;
	@MockitoBean CustomerQueryService customers;
	@MockitoBean CartApplicationService carts;
	@MockitoBean CatalogModuleApi catalog;
	@MockitoBean PaymentEventPublisher events;

	@Test
	void createsOrderReservationAndPendingPaymentOnceForSelectedItems() {
		Fixture fixture = fixture(FulfillmentType.PICKUP);
		CheckoutOrderView first = checkout.checkout(fixture.command());
		CheckoutOrderView replay = checkout.checkout(fixture.command());
		assertEquals(first, replay);
		assertEquals("PENDING_PAYMENT", first.status());
		assertEquals(new BigDecimal("24.00"), first.total());
		assertEquals(BigDecimal.ZERO.setScale(2), first.deliveryFee());
		var payment = payments.findByReference(PaymentReferenceType.ORDER, first.orderId()).orElseThrow();
		assertEquals(first.paymentId(), payment.id());
		assertEquals(PaymentStatus.PENDING, payment.status());
		assertEquals(first.total(), payment.amount());
		assertEquals(1, jdbc.queryForObject("select count(*) from orders.checkout_order where id = ?",
				Integer.class, first.orderId()));
		assertEquals(1, jdbc.queryForObject("select count(*) from orders.checkout_order_item where order_id = ?",
				Integer.class, first.orderId()));
		verify(catalog, times(1)).reserve(eq("ORDER"), eq(first.orderId()), any(),
				eq(fixture.command().actorId()), eq(fixture.command().correlationId()));
		verify(carts, times(1)).convertSelection(eq(fixture.command().customerId()),
				eq(fixture.cartId()), eq(3L), eq(first.orderId()), eq(fixture.command().cartItemIds()));
	}

	@Test
	void deliveryExcludesDeprecatedFeeConfigurationAndKeepsOwnedAddressSnapshot() {
		Fixture fixture = fixture(FulfillmentType.DELIVERY);
		CheckoutOrderView result = checkout.checkout(fixture.command());
		assertEquals(new BigDecimal("24.00"), result.subtotal());
		assertEquals(new BigDecimal("24.00"), result.total());
		assertEquals(new BigDecimal("0.00"), result.deliveryFee());
		assertEquals(result.total(), payments.findByReference(PaymentReferenceType.ORDER,
				result.orderId()).orElseThrow().amount());
		assertEquals(1, jdbc.queryForObject("""
				select count(*) from orders.checkout_order
				where id = ? and address_snapshot->>'addressId' = ?
				  and delivery_fee = 0 and total = subtotal and not legacy_delivery_fee
				""", Integer.class, result.orderId(), fixture.command().addressId().toString()));
		assertEquals(result, checkout.checkout(fixture.command()));
	}

	@Test
	void replayAndOwnedReadPreservePersistedHistoricalDeliveryAmounts() {
		Fixture fixture = fixture(FulfillmentType.DELIVERY);
		CheckoutOrderView created = checkout.checkout(fixture.command());
		jdbc.update("""
				update orders.checkout_order
				set delivery_fee = 7.50, total = 31.50, legacy_delivery_fee = true
				where id = ?
				""", created.orderId());
		jdbc.update("update payment.payment set amount = 31.50 where id = ?", created.paymentId());

		CheckoutOrderView replay = checkout.checkout(fixture.command());
		assertEquals(created.orderId(), replay.orderId());
		assertEquals(new BigDecimal("7.50"), replay.deliveryFee());
		assertEquals(new BigDecimal("31.50"), replay.total());
		assertEquals(replay, orders.findOwned(created.orderId(), fixture.command().customerId())
				.orElseThrow());
		assertEquals(replay.total(), payments.findByReference(PaymentReferenceType.ORDER,
				created.orderId()).orElseThrow().amount());
	}

	@Test
	void cartConversionFailureRollsBackOrderAndPayment() {
		Fixture fixture = fixture(FulfillmentType.PICKUP);
		int before = jdbc.queryForObject("select count(*) from payment.payment where reference_type = 'ORDER'",
				Integer.class);
		doThrow(new IllegalStateException("cart changed")).when(carts).convertSelection(
				eq(fixture.command().customerId()), eq(fixture.cartId()), eq(3L), any(), any());
		assertThrows(IllegalStateException.class, () -> checkout.checkout(fixture.command()));
		assertEquals(0, jdbc.queryForObject("select count(*) from orders.checkout_order where request_id = ?",
				Integer.class, fixture.command().requestId()));
		assertEquals(before, jdbc.queryForObject("select count(*) from payment.payment where reference_type = 'ORDER'",
				Integer.class));
	}

	@Test
	void requestReplayWithDifferentSelectionIsRejected() {
		Fixture fixture = fixture(FulfillmentType.PICKUP);
		checkout.checkout(fixture.command());
		CheckoutCommand changed = new CheckoutCommand(fixture.command().requestId(),
				fixture.command().customerId(), 4, fixture.command().cartItemIds(),
				FulfillmentType.PICKUP, null, fixture.command().actorId(), fixture.command().correlationId());
		assertThrows(IllegalStateException.class, () -> checkout.checkout(changed));
	}

	@Test
	void mismatchedReservationCannotCreatePayment() {
		Fixture fixture = fixture(FulfillmentType.PICKUP);
		when(catalog.reserve(eq("ORDER"), any(UUID.class), any(), eq(fixture.command().actorId()),
				eq(fixture.command().correlationId()))).thenAnswer(invocation -> new CatalogReservationResult(
					UUID.randomUUID(), "ORDER", invocation.getArgument(1), "RESERVED",
					Instant.now(), null, null, List.of()));
		int before = jdbc.queryForObject("select count(*) from payment.payment where reference_type = 'ORDER'",
				Integer.class);
		assertThrows(IllegalStateException.class, () -> checkout.checkout(fixture.command()));
		assertEquals(before, jdbc.queryForObject("select count(*) from payment.payment where reference_type = 'ORDER'",
				Integer.class));
	}

	@Test
	void deliveryRejectsMissingFalseAndUnknownVersionBeforeFinancialOrInventoryWork() {
		Fixture fixture = fixture(FulfillmentType.DELIVERY);
		for (CheckoutCommand invalid : List.of(withAcceptance(fixture.command(), false, null),
				withAcceptance(fixture.command(), false, DeliveryPolicy.VERSION),
				withAcceptance(fixture.command(), true, "forged-or-stale-version"))) {
			assertThrows(com.spacefit.order.application.InvalidDeliveryAcceptanceException.class,
					() -> checkout.checkout(invalid));
		}
		verify(catalog, never()).reserve(any(), any(), any(), any(), any());
		assertEquals(0, jdbc.queryForObject("select count(*) from orders.checkout_order where request_id=?",
				Integer.class, fixture.command().requestId()));
	}

	@Test
	void deliveryPersistsServerSnapshotAndSingleAuditAndDatabasePreventsRewritingHistory() {
		Fixture fixture = fixture(FulfillmentType.DELIVERY);
		Instant before = Instant.now();
		var created = checkout.checkout(fixture.command());
		var acceptance = created.deliveryAcceptance();
		assertNotNull(acceptance);
		assertEquals(DeliveryPolicy.ID, acceptance.policyId());
		assertEquals(DeliveryPolicy.VERSION, acceptance.version());
		assertEquals(DeliveryPolicy.NOTICE, acceptance.notice());
		assertTrue(acceptance.provisional());
		assertFalse(acceptance.acceptedAt().isBefore(before.minusMillis(1)));
		assertFalse(acceptance.acceptedAt().isAfter(Instant.now()));
		assertEquals(created, checkout.checkout(fixture.command()));
		assertEquals(created, orders.findOwned(created.orderId(), fixture.command().customerId()).orElseThrow());
		assertTrue(orders.findOwned(created.orderId(), UUID.randomUUID()).isEmpty());
		assertEquals(1, jdbc.queryForObject("""
				select count(*) from identity.audit_log where action='ORDER_DELIVERY_ACCEPTED'
				and resource_id=? and user_id=? and correlation_id=? and metadata->>'version'=?
				""", Integer.class, created.orderId().toString(), fixture.command().actorId(),
				fixture.command().correlationId(), DeliveryPolicy.VERSION));
		assertThrows(org.springframework.dao.DataAccessException.class, () -> jdbc.update(
				"update orders.checkout_order set delivery_acceptance = jsonb_set(delivery_acceptance, '{version}', '\"forged\"') where id=?", created.orderId()));
		assertThrows(org.springframework.dao.DataAccessException.class, () -> jdbc.update(
				"update orders.checkout_order set delivery_acceptance=null, delivery_acceptance_actor_id=null, delivery_acceptance_correlation_id=null where id=?", created.orderId()));
		assertThrows(org.springframework.dao.DataAccessException.class, () -> jdbc.update(
				"delete from orders.checkout_order where id=?", created.orderId()));
		assertThrows(IllegalStateException.class, () -> checkout.checkout(withAcceptance(fixture.command(), true, "different-version")));
	}

	@Test
	void concurrentDeliveryReplayCreatesOneOrderAndAcceptanceAudit() throws Exception {
		Fixture fixture = fixture(FulfillmentType.DELIVERY);
		var start = new java.util.concurrent.CountDownLatch(1);
		try (var executor = java.util.concurrent.Executors.newFixedThreadPool(2)) {
			var first = executor.submit(() -> { start.await(); return checkout.checkout(fixture.command()); });
			var second = executor.submit(() -> { start.await(); return checkout.checkout(fixture.command()); });
			start.countDown();
			var result = first.get(30, java.util.concurrent.TimeUnit.SECONDS);
			assertEquals(result, second.get(30, java.util.concurrent.TimeUnit.SECONDS));
			assertEquals(1, jdbc.queryForObject("select count(*) from identity.audit_log where action='ORDER_DELIVERY_ACCEPTED' and resource_id=?",
					Integer.class, result.orderId().toString()));
			verify(catalog, times(1)).reserve(eq("ORDER"), eq(result.orderId()), any(), any(), any());
		}
	}

	@Test
	void failedDeliveryConversionRollsBackAcceptanceAuditAndFinancialRecord() {
		Fixture fixture = fixture(FulfillmentType.DELIVERY);
		int paymentsBefore = jdbc.queryForObject("select count(*) from payment.payment", Integer.class);
		doThrow(new IllegalStateException("cart changed")).when(carts).convertSelection(
				eq(fixture.command().customerId()), eq(fixture.cartId()), eq(3L), any(), any());
		assertThrows(IllegalStateException.class, () -> checkout.checkout(fixture.command()));
		assertEquals(0, jdbc.queryForObject("select count(*) from orders.checkout_order where request_id=?", Integer.class, fixture.command().requestId()));
		assertEquals(0, jdbc.queryForObject("select count(*) from identity.audit_log where action='ORDER_DELIVERY_ACCEPTED' and correlation_id=?",
				Integer.class, fixture.command().correlationId()));
		assertEquals(paymentsBefore, jdbc.queryForObject("select count(*) from payment.payment", Integer.class));
	}

	private static CheckoutCommand withAcceptance(CheckoutCommand source, boolean accepted, String version) {
		return new CheckoutCommand(source.requestId(), source.customerId(), source.cartVersion(), source.cartItemIds(),
				source.fulfillmentType(), source.addressId(), source.actorId(), source.correlationId(), accepted, version);
	}

	private Fixture fixture(FulfillmentType fulfillment) {

		UUID customerId = UUID.randomUUID();
		UUID cartId = UUID.randomUUID();
		UUID cartItemId = UUID.randomUUID();
		UUID variantId = UUID.randomUUID();
		UUID productId = UUID.randomUUID();
		UUID addressId = fulfillment == FulfillmentType.DELIVERY ? UUID.randomUUID() : null;
		CheckoutCommand command = new CheckoutCommand(UUID.randomUUID(), customerId, 3,
				List.of(cartItemId), fulfillment, addressId, UUID.randomUUID(), UUID.randomUUID(),
				fulfillment == FulfillmentType.DELIVERY, fulfillment == FulfillmentType.DELIVERY ? DeliveryPolicy.VERSION : null);
		jdbc.update("""
				insert into identity.app_user (id, email, password_hash, active, failed_login_attempts, created_at, updated_at, version)
				values (?, ?, 'test-only', true, 0, now(), now(), 0)
				""", command.actorId(), command.actorId() + "@example.invalid");
		when(customers.getForCheckout(customerId))
				.thenReturn(new CustomerCheckoutView(customerId, "Customer", null));
		if (addressId != null) {
			when(customers.getAddressForCheckout(customerId, addressId))
					.thenReturn(new AddressSnapshot(addressId, "Customer", "39400000", "Rua Um",
							"10", null, "Centro", "Montes Claros", "MG", "BR"));
		}
		when(carts.getCheckoutSnapshot(eq(customerId), eq(command.cartItemIds())))
				.thenReturn(new CartSnapshot(cartId, 3, customerId,
						List.of(new CartSnapshotItem(cartItemId, variantId, 2))));
		when(catalog.quoteForOrder(any()))
				.thenReturn(List.of(new CatalogOrderQuote(productId, variantId, "Product", "SKU-1",
						new BigDecimal("12.00"), new BigDecimal("5.00"), 2, 10, true)));
		when(catalog.reserve(eq("ORDER"), any(UUID.class), any(), eq(command.actorId()),
				eq(command.correlationId()))).thenAnswer(invocation -> new CatalogReservationResult(
					UUID.randomUUID(), "ORDER", invocation.getArgument(1), "RESERVED",
					Instant.now(), null, null, List.of(new CatalogItemRequest(variantId, 2))));
		return new Fixture(command, cartId);
	}

	private record Fixture(CheckoutCommand command, UUID cartId) { }
}
