package com.spacefit.payment.infrastructure.provider.fake;

import com.spacefit.payment.PaymentProviderType;
import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.application.PaymentProviderIdempotencyConflictException;
import com.spacefit.payment.application.PaymentProviderTemporaryException;
import com.spacefit.payment.application.port.PaymentProvider;
import com.spacefit.payment.application.port.ProviderPaymentCommand;
import com.spacefit.payment.application.port.ProviderResult;
import com.spacefit.payment.domain.PaymentValidationException;
import com.spacefit.payment.domain.payment.PaymentFailureCode;
import com.spacefit.payment.domain.payment.PaymentMethod;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** No-network provider with stable results and one server-configured outcome policy. */
public final class FakePaymentProvider implements PaymentProvider {
	private final FakePaymentMode mode;
	private final ConcurrentHashMap<UUID, Entry> results = new ConcurrentHashMap<>();

	public FakePaymentProvider(FakePaymentMode mode) {
		this.mode = Objects.requireNonNull(mode, "Fake payment mode is required");
	}

	@Override
	public PaymentProviderType type() {
		return PaymentProviderType.FAKE;
	}

	@Override
	public ProviderResult process(ProviderPaymentCommand command) {
		if (command == null || command.method() != PaymentMethod.FAKE) {
			throw new PaymentValidationException("Fake provider requires the FAKE payment method");
		}
		Fingerprint fingerprint = new Fingerprint(command.paymentId(), command.referenceType(),
				command.referenceId(), command.amount(), command.currency(), command.method());
		Entry entry = results.compute(command.idempotencyKey(), (key, previous) -> {
			if (previous != null) {
				if (!previous.fingerprint().equals(fingerprint)) {
					throw new PaymentProviderIdempotencyConflictException();
				}
				if (previous.result() != null) return previous;
			}
			return switch (mode) {
				case ALWAYS_APPROVE, FAIL_ONCE_THEN_APPROVE ->
						previous == null && mode == FakePaymentMode.FAIL_ONCE_THEN_APPROVE
								? new Entry(fingerprint, null)
								: new Entry(fingerprint, ProviderResult.approved(externalPaymentId(key)));
				case ALWAYS_REJECT -> new Entry(fingerprint,
						ProviderResult.rejected(externalPaymentId(key), PaymentFailureCode.DECLINED));
				case ALWAYS_RETRYABLE_ERROR -> new Entry(fingerprint, null);
			};
		});
		if (entry.result() == null) throw new PaymentProviderTemporaryException();
		return entry.result();
	}

	private static String externalPaymentId(UUID key) {
		return "fake-" + key;
	}

	private record Fingerprint(UUID paymentId, PaymentReferenceType referenceType,
			UUID referenceId, BigDecimal amount, String currency, PaymentMethod method) { }
	private record Entry(Fingerprint fingerprint, ProviderResult result) { }
}
