package com.spacefit.order;

import com.spacefit.catalog.CatalogReservationResult;
import com.spacefit.catalog.application.CatalogModuleApi;
import com.spacefit.order.application.OrderPaymentAmountMismatchException;
import com.spacefit.order.application.OrderPaymentEventService;
import com.spacefit.payment.CreatePendingPaymentCommand;
import com.spacefit.payment.PaymentApi;
import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.application.PaymentResultApplicationService;
import com.spacefit.payment.domain.payment.PaymentFailureCode;
import com.spacefit.payment.events.PaymentApprovedEvent;
import com.spacefit.payment.events.PaymentRejectedEvent;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.events.FailedEventPublications;
import org.springframework.modulith.events.ResubmissionOptions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.dao.DataIntegrityViolationException;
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
		"spacefit.messaging.dispatch-interval=1h"})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class OrderPaymentEventIntegrationTest {
	@Container
	@ServiceConnection
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine")
			.withDatabaseName("spacefit_order_payment_event_test")
			.withUsername("spacefit")
			.withPassword("spacefit_test");

	@Autowired PaymentApi paymentApi;
	@Autowired PaymentResultApplicationService results;
	@Autowired OrderPaymentEventService orderEvents;
	@Autowired FailedEventPublications failedPublications;
	@Autowired JdbcTemplate jdbc;
	@MockitoBean CatalogModuleApi catalog;

	@Test
	void approvedEventConsumesReservationAndDuplicateDoesNotConsumeAgain() throws Exception {
		Fixture fixture = fixture();
		when(catalog.consumeReservation(eq("ORDER"), eq(fixture.orderId()), any(), any()))
				.thenReturn(reservation(fixture, "CONSUMED"));
		results.approvePayment(fixture.paymentId(), UUID.randomUUID());
		awaitStatus(fixture.orderId(), "IN_PREPARATION");
		awaitPublication(fixture.orderId(), "com.spacefit.payment.events.PaymentApprovedEvent");
		assertEquals("APPROVED", paymentStatus(fixture.orderId()));
		assertEquals(1, jdbc.queryForObject("""
				select count(*) from orders.checkout_order
				where id = ? and in_preparation_at = payment_resolved_at
				  and in_preparation_actor_id is not null
				  and in_preparation_correlation_id is not null
				  and shipped_at is null and delivered_at is null
				""", Integer.class, fixture.orderId()));
		var duplicate = new PaymentApprovedEvent(UUID.randomUUID(), UUID.randomUUID(),
				fixture.paymentId(), PaymentReferenceType.ORDER, fixture.orderId(),
				com.spacefit.payment.PaymentProviderType.FAKE, new BigDecimal("10.00"), "BRL",
				null, Instant.now(), PaymentApprovedEvent.EVENT_TYPE, PaymentApprovedEvent.VERSION);
		orderEvents.approved(duplicate);
		verify(catalog, times(1)).consumeReservation(eq("ORDER"), eq(fixture.orderId()),
				any(), any());
		assertEquals(1L, version(fixture.orderId()));
	}

	@Test
	void rejectedEventReleasesReservationAndCancelsOrder() throws Exception {
		Fixture fixture = fixture();
		when(catalog.releaseReservation(eq("ORDER"), eq(fixture.orderId()), any(), any()))
				.thenReturn(reservation(fixture, "RELEASED"));
		results.rejectPayment(fixture.paymentId(), PaymentFailureCode.DECLINED, UUID.randomUUID());
		awaitStatus(fixture.orderId(), "CANCELLED");
		awaitPublication(fixture.orderId(), "com.spacefit.payment.events.PaymentRejectedEvent");
		assertEquals("REJECTED", paymentStatus(fixture.orderId()));
		assertEquals(1, jdbc.queryForObject("""
				select count(*) from orders.checkout_order
				where id = ? and cancelled_at = payment_resolved_at
				  and cancelled_actor_id is not null
				  and cancelled_correlation_id is not null and not legacy_lifecycle
				""", Integer.class, fixture.orderId()));
		var duplicate = new PaymentRejectedEvent(UUID.randomUUID(), UUID.randomUUID(),
				fixture.paymentId(), PaymentReferenceType.ORDER, fixture.orderId(),
				com.spacefit.payment.PaymentProviderType.FAKE, PaymentFailureCode.DECLINED,
				Instant.now(), PaymentRejectedEvent.EVENT_TYPE, PaymentRejectedEvent.VERSION);
		orderEvents.rejected(duplicate);
		verify(catalog, times(1)).releaseReservation(eq("ORDER"), eq(fixture.orderId()),
				any(), any());
		assertEquals(1L, version(fixture.orderId()));
	}

	@Test
	void mismatchedApprovalDoesNotConsumeOrChangeOrder() {
		Fixture fixture = fixture();
		var invalid = new PaymentApprovedEvent(UUID.randomUUID(), UUID.randomUUID(),
				fixture.paymentId(), PaymentReferenceType.ORDER, fixture.orderId(),
				com.spacefit.payment.PaymentProviderType.FAKE, new BigDecimal("11.00"), "BRL",
				null, Instant.now(), PaymentApprovedEvent.EVENT_TYPE, PaymentApprovedEvent.VERSION);
		assertThrows(OrderPaymentAmountMismatchException.class, () -> orderEvents.approved(invalid));
		assertEquals("PENDING_PAYMENT", status(fixture.orderId()));
		verify(catalog, never()).consumeReservation(eq("ORDER"), eq(fixture.orderId()), any(), any());
	}

	@Test
	void migrationRetainsLegacyPaidWithoutFabricatedAuditAndRejectsInvalidShipment() {
		Fixture fixture = fixture();
		jdbc.update("""
				update orders.checkout_order
				set status = 'PAID', payment_status = 'APPROVED',
				    payment_resolved_at = now(), legacy_lifecycle = true
				where id = ?
				""", fixture.orderId());
		assertEquals("PAID", status(fixture.orderId()));
		assertEquals(0, jdbc.queryForObject("""
				select count(*) from orders.checkout_order
				where id = ? and (in_preparation_at is not null or
				    in_preparation_actor_id is not null or shipped_at is not null)
				""", Integer.class, fixture.orderId()));
		assertThrows(DataIntegrityViolationException.class, () -> jdbc.update("""
				update orders.checkout_order set status = 'SHIPPED' where id = ?
				""", fixture.orderId()));
		assertEquals("PAID", status(fixture.orderId()));
	}

	@Test
	void failedReservationConsumptionCanBeReplayedFromRegistry() throws Exception {
		Fixture fixture = fixture();
		when(catalog.consumeReservation(eq("ORDER"), eq(fixture.orderId()), any(), any()))
				.thenReturn(new CatalogReservationResult(UUID.randomUUID(), "ORDER",
						fixture.orderId(), "CONSUMED", Instant.now(), Instant.now(), null,
						List.of()));
		results.approvePayment(fixture.paymentId(), UUID.randomUUID());
		awaitPublication(fixture.orderId(), "com.spacefit.payment.events.PaymentApprovedEvent", "FAILED");
		assertEquals("PENDING_PAYMENT", status(fixture.orderId()));
		when(catalog.consumeReservation(eq("ORDER"), eq(fixture.orderId()), any(), any()))
				.thenReturn(reservation(fixture, "CONSUMED"));
		failedPublications.resubmit(ResubmissionOptions.defaults());
		awaitStatus(fixture.orderId(), "IN_PREPARATION");
		awaitPublication(fixture.orderId(), "com.spacefit.payment.events.PaymentApprovedEvent", "COMPLETED");
		verify(catalog, times(2)).consumeReservation(eq("ORDER"), eq(fixture.orderId()),
				any(), any());
	}

	private Fixture fixture() {
		UUID orderId = UUID.randomUUID();
		UUID reservationId = UUID.randomUUID();
		var payment = paymentApi.createPending(new CreatePendingPaymentCommand(PaymentReferenceType.ORDER,
				orderId, new BigDecimal("10.00"), UUID.randomUUID()));
		jdbc.update("""
				insert into orders.checkout_order
				(id, request_id, request_fingerprint, order_number, customer_id, cart_id,
				 cart_version, payment_id, reservation_id, fulfillment_type, status,
				 subtotal, delivery_fee, total, created_at)
				values (?, ?, ?, ?, ?, ?, 0, ?, ?, 'PICKUP', 'PENDING_PAYMENT',
				        10.00, 0.00, 10.00, now())
				""", orderId, UUID.randomUUID(), "0".repeat(64),
				"SF-%08d".formatted(jdbc.queryForObject("select nextval('orders.order_number_seq')", Long.class)),
				UUID.randomUUID(), UUID.randomUUID(), payment.paymentId(), reservationId);
		return new Fixture(orderId, payment.paymentId(), reservationId);
	}

	private static CatalogReservationResult reservation(Fixture fixture, String status) {
		return new CatalogReservationResult(fixture.reservationId(), "ORDER", fixture.orderId(),
				status, Instant.now(), "CONSUMED".equals(status) ? Instant.now() : null,
				"RELEASED".equals(status) ? Instant.now() : null, List.of());
	}

	private void awaitStatus(UUID orderId, String expected) throws InterruptedException {
		for (int i = 0; i < 100; i++) {
			if (expected.equals(status(orderId))) return;
			Thread.sleep(50);
		}
		fail("Order did not reach " + expected + "; current status=" + status(orderId));
	}

	private String status(UUID orderId) {
		return jdbc.queryForObject("select status from orders.checkout_order where id = ?",
				String.class, orderId);
	}

	private void awaitPublication(UUID orderId, String eventType) throws InterruptedException {
		awaitPublication(orderId, eventType, "COMPLETED");
	}

	private void awaitPublication(UUID orderId, String eventType, String expectedStatus)
			throws InterruptedException {
		for (int i = 0; i < 100; i++) {
			Integer completed = jdbc.queryForObject("""
					select count(*) from event_publication
					where event_type = ? and status = ? and serialized_event like ?
					""", Integer.class, eventType, expectedStatus, "%" + orderId + "%");
			if (completed != null && completed > 0) return;
			Thread.sleep(50);
		}
		fail("Event publication did not reach " + expectedStatus + ": " + eventType);
	}

	private String paymentStatus(UUID orderId) {
		return jdbc.queryForObject("select payment_status from orders.checkout_order where id = ?",
				String.class, orderId);
	}

	private long version(UUID orderId) {
		return jdbc.queryForObject("select version from orders.checkout_order where id = ?",
				Long.class, orderId);
	}

	private record Fixture(UUID orderId, UUID paymentId, UUID reservationId) { }
}
