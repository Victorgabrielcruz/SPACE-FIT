package com.spacefit.payment.application;

import com.spacefit.payment.CreateCounterSalePaymentCommand;
import com.spacefit.payment.PaymentProviderType;
import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.PaymentStatus;
import com.spacefit.payment.PaymentView;
import com.spacefit.payment.application.port.PaymentEventPublisher;
import com.spacefit.payment.application.port.PaymentRepository;
import com.spacefit.payment.domain.PaymentValidationException;
import com.spacefit.payment.domain.payment.Payment;
import com.spacefit.payment.events.PaymentApprovedEvent;
import com.spacefit.payment.events.PaymentCreatedEvent;
import com.spacefit.payment.events.PaymentRejectedEvent;
import com.spacefit.payment.infrastructure.provider.fake.FakePaymentMode;
import com.spacefit.payment.infrastructure.provider.fake.FakePaymentProvider;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CounterSalePaymentTest {
	private final UUID paymentId = UUID.randomUUID();
	private final UUID saleId = UUID.randomUUID();
	private final UUID correlationId = UUID.randomUUID();
	private final PaymentRepository payments = mock(PaymentRepository.class);
	private final PaymentEventPublisher events = mock(PaymentEventPublisher.class);
	private final AtomicReference<Payment> stored = new AtomicReference<>();
	private final Clock clock = Clock.fixed(Instant.parse("2026-09-13T12:00:00Z"), ZoneOffset.UTC);

	@Test
	void approvesSynchronouslyAndReplaysWithoutCallingFakeAgain() {
		FakePaymentProvider fake = spy(new FakePaymentProvider(FakePaymentMode.ALWAYS_APPROVE));
		PaymentApplicationService service = service(fake);
		CreateCounterSalePaymentCommand command = command("25.00");

		PaymentView first = service.createAndProcessCounterSale(command);
		PaymentView replay = service.createAndProcessCounterSale(command);

		assertEquals(PaymentStatus.APPROVED, first.status());
		assertEquals(first, replay);
		assertEquals(paymentId, first.paymentId());
		assertEquals(PaymentProviderType.FAKE, first.provider());
		assertEquals(PaymentReferenceType.COUNTER_SALE, first.referenceType());
		verify(fake, times(1)).process(any());
		verify(events, times(1)).publish(any(PaymentCreatedEvent.class));
		verify(events, times(1)).publish(any(PaymentApprovedEvent.class));
		verify(events, never()).publish(any(PaymentRejectedEvent.class));
		assertThrows(PaymentReferenceConflictException.class,
				() -> service.createAndProcessCounterSale(command("26.00")));
	}

	@Test
	void rejectsCommerciallyAndDoesNotApproveTheSale() {
		FakePaymentProvider fake = spy(new FakePaymentProvider(FakePaymentMode.ALWAYS_REJECT));
		PaymentApplicationService service = service(fake);

		PaymentView rejected = service.createAndProcessCounterSale(command("25.00"));
		PaymentView replay = service.createAndProcessCounterSale(command("25.00"));

		assertEquals(PaymentStatus.REJECTED, rejected.status());
		assertEquals("DECLINED", rejected.failureCode());
		assertEquals(rejected, replay);
		verify(fake, times(1)).process(any());
		verify(events, times(1)).publish(any(PaymentCreatedEvent.class));
		verify(events, times(1)).publish(any(PaymentRejectedEvent.class));
		verify(events, never()).publish(any(PaymentApprovedEvent.class));
	}

	@Test
	void persistsPendingPaymentForTransientRetryUsingTheSameFakeKey() {
		FakePaymentProvider fake = spy(new FakePaymentProvider(FakePaymentMode.FAIL_ONCE_THEN_APPROVE));
		PaymentApplicationService service = service(fake);

		PaymentView pending = service.createAndProcessCounterSale(command("25.00"));
		PaymentView approved = service.createAndProcessCounterSale(command("25.00"));

		assertEquals(PaymentStatus.PENDING, pending.status());
		assertEquals(PaymentStatus.APPROVED, approved.status());
		assertEquals(pending.paymentId(), approved.paymentId());
		verify(fake, times(2)).process(any());
		verify(events, times(1)).publish(any(PaymentCreatedEvent.class));
		verify(events, times(1)).publish(any(PaymentApprovedEvent.class));
	}

	@Test
	void validatesTrustedInputBeforeTouchingTheRepository() {
		PaymentApplicationService service = service(new FakePaymentProvider(FakePaymentMode.ALWAYS_APPROVE));
		assertThrows(PaymentValidationException.class,
				() -> service.createAndProcessCounterSale(null));
		assertThrows(PaymentValidationException.class,
				() -> service.createAndProcessCounterSale(command("0.00")));
		verify(payments, never()).lockReferenceForCreate(any(), any());
	}

	private PaymentApplicationService service(FakePaymentProvider fake) {
		when(payments.findByReference(PaymentReferenceType.COUNTER_SALE, saleId))
				.thenAnswer(call -> Optional.ofNullable(stored.get()));
		when(payments.save(any(Payment.class))).thenAnswer(call -> {
			Payment payment = call.getArgument(0);
			stored.set(payment);
			return payment;
		});
		return new PaymentApplicationService(payments, type -> PaymentProviderType.MERCADO_PAGO,
				() -> paymentId, events, fake,
				org.mockito.Mockito.mock(com.spacefit.payment.application.port.AttemptInstructionStore.class),
				org.mockito.Mockito.mock(com.spacefit.messaging.BusinessMessagePublisher.class), clock);
	}

	private CreateCounterSalePaymentCommand command(String amount) {
		return new CreateCounterSalePaymentCommand(saleId, new BigDecimal(amount), correlationId);
	}
}
