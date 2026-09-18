package com.spacefit.payment.infrastructure.provider.fake;

import com.spacefit.payment.PaymentProviderType;
import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.application.PaymentProviderIdempotencyConflictException;
import com.spacefit.payment.application.PaymentProviderTemporaryException;
import com.spacefit.payment.application.port.ProviderPaymentCommand;
import com.spacefit.payment.application.port.ProviderResult;
import com.spacefit.payment.application.port.ProviderResultStatus;
import com.spacefit.payment.domain.PaymentValidationException;
import com.spacefit.payment.domain.payment.PaymentFailureCode;
import com.spacefit.payment.domain.payment.PaymentMethod;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class FakePaymentProviderTest {
	@Test
	void approvesWithStableExternalIdAndReplaysSameKey() {
		FakePaymentProvider fake = new FakePaymentProvider(FakePaymentMode.ALWAYS_APPROVE);
		ProviderPaymentCommand command = command(UUID.randomUUID(), "10.00");
		ProviderResult first = fake.process(command);
		ProviderResult replay = fake.process(new ProviderPaymentCommand(command.idempotencyKey(),
				command.paymentId(), command.referenceType(), command.referenceId(),
				new BigDecimal("10.0"), "BRL", UUID.randomUUID(), PaymentMethod.FAKE));
		assertSame(first, replay);
		assertEquals(PaymentProviderType.FAKE, fake.type());
		assertEquals(ProviderResultStatus.APPROVED, first.status());
		assertEquals("fake-" + command.idempotencyKey(), first.externalPaymentId());
		assertNull(first.failureCode());
		assertEquals(first, new FakePaymentProvider(FakePaymentMode.ALWAYS_APPROVE).process(command));
		assertNotEquals(first.externalPaymentId(), fake.process(command(UUID.randomUUID(), "10.00"))
				.externalPaymentId());
	}

	@Test
	void rejectsOnlyFromServerModeAndDetectsKeyReuseWithOtherAmount() {
		FakePaymentProvider fake = new FakePaymentProvider(FakePaymentMode.ALWAYS_REJECT);
		ProviderPaymentCommand command = command(UUID.randomUUID(), "10.00");
		ProviderResult rejected = fake.process(command);
		assertEquals(ProviderResultStatus.REJECTED, rejected.status());
		assertEquals(PaymentFailureCode.DECLINED, rejected.failureCode());
		assertSame(rejected, fake.process(command));
		assertThrows(PaymentProviderIdempotencyConflictException.class,
				() -> fake.process(new ProviderPaymentCommand(command.idempotencyKey(),
						command.paymentId(), command.referenceType(), command.referenceId(),
						new BigDecimal("11.00"), "BRL", command.correlationId(), PaymentMethod.FAKE)));
	}

	@Test
	void temporaryModesNeverBecomeCommercialRejection() {
		ProviderPaymentCommand command = command(UUID.randomUUID(), "10.00");
		FakePaymentProvider alwaysError = new FakePaymentProvider(FakePaymentMode.ALWAYS_RETRYABLE_ERROR);
		assertThrows(PaymentProviderTemporaryException.class, () -> alwaysError.process(command));
		assertThrows(PaymentProviderTemporaryException.class, () -> alwaysError.process(command));

		FakePaymentProvider once = new FakePaymentProvider(FakePaymentMode.FAIL_ONCE_THEN_APPROVE);
		assertThrows(PaymentProviderTemporaryException.class, () -> once.process(command));
		ProviderResult approved = once.process(command);
		assertEquals(ProviderResultStatus.APPROVED, approved.status());
		assertSame(approved, once.process(command));
	}

	@Test
	void rejectsUnsupportedMethodAndInvalidProviderCommand() {
		FakePaymentProvider fake = new FakePaymentProvider(FakePaymentMode.ALWAYS_APPROVE);
		ProviderPaymentCommand command = command(UUID.randomUUID(), "10.00");
		assertThrows(PaymentValidationException.class,
				() -> fake.process(new ProviderPaymentCommand(command.idempotencyKey(),
						command.paymentId(), command.referenceType(), command.referenceId(),
						command.amount(), "BRL", command.correlationId(), PaymentMethod.PIX)));
		assertThrows(PaymentValidationException.class,
				() -> new ProviderPaymentCommand(command.idempotencyKey(), command.paymentId(),
						command.referenceType(), command.referenceId(), new BigDecimal("0.00"),
						"BRL", command.correlationId(), PaymentMethod.FAKE));
		assertThrows(PaymentValidationException.class,
				() -> new ProviderPaymentCommand(command.idempotencyKey(), command.paymentId(),
						command.referenceType(), command.referenceId(), new BigDecimal("10.00"),
						"USD", command.correlationId(), PaymentMethod.FAKE));
	}

	private static ProviderPaymentCommand command(UUID key, String amount) {
		return new ProviderPaymentCommand(key, UUID.randomUUID(), PaymentReferenceType.ORDER,
				UUID.randomUUID(), new BigDecimal(amount), "BRL", UUID.randomUUID(), PaymentMethod.FAKE);
	}
}
