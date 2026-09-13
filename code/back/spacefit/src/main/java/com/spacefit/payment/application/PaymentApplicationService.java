package com.spacefit.payment.application;

import com.spacefit.payment.CreatePendingPaymentCommand;
import com.spacefit.payment.PaymentApi;
import com.spacefit.payment.PaymentProviderType;
import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.PaymentView;
import com.spacefit.payment.application.port.PaymentIdGenerator;
import com.spacefit.payment.application.port.PaymentProviderResolver;
import com.spacefit.payment.application.port.PaymentRepository;
import com.spacefit.payment.domain.PaymentValidationException;
import com.spacefit.payment.domain.payment.Payment;
import com.spacefit.payment.domain.payment.PaymentAmount;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.UUID;

@Service
public class PaymentApplicationService implements PaymentApi {
	private final PaymentRepository payments;
	private final PaymentProviderResolver providerResolver;
	private final PaymentIdGenerator ids;
	private final Clock clock;

	public PaymentApplicationService(PaymentRepository payments, PaymentProviderResolver providerResolver,
			PaymentIdGenerator ids, Clock clock) {
		this.payments = payments;
		this.providerResolver = providerResolver;
		this.ids = ids;
		this.clock = clock;
	}

	@Override
	@Transactional
	public PaymentView createPending(CreatePendingPaymentCommand command) {
		validate(command);
		PaymentAmount amount = new PaymentAmount(command.amount());
		payments.lockReferenceForCreate(command.referenceType(), command.referenceId());
		return payments.findByReference(command.referenceType(), command.referenceId())
				.map(existing -> {
					if (existing.amount().compareTo(amount.value()) != 0) {
						throw new PaymentReferenceConflictException(command.referenceType(), command.referenceId());
					}
					return view(existing);
				})
				.orElseGet(() -> view(payments.save(Payment.create(ids.generate(), command.referenceType(),
						command.referenceId(), providerForNewPayment(command.referenceType()),
						amount.value(), clock.instant()))));
	}

	private PaymentProviderType providerForNewPayment(PaymentReferenceType type) {
		return type == PaymentReferenceType.COUNTER_SALE
				? PaymentProviderType.FAKE : providerResolver.resolve(type);
	}

	@Override
	@Transactional
	public PaymentView cancelPending(UUID paymentId, UUID referenceId) {
		if (paymentId == null || referenceId == null) {
			throw new PaymentValidationException("Payment and reference ids are required");
		}
		Payment payment = payments.findByIdForUpdate(paymentId)
				.orElseThrow(() -> new PaymentNotFoundException(paymentId));
		if (!payment.referenceId().equals(referenceId)) {
			throw new PaymentReferenceConflictException(payment.referenceType(), referenceId);
		}
		return view(payment.cancelPending(clock.instant()) ? payments.save(payment) : payment);
	}

	private static void validate(CreatePendingPaymentCommand command) {
		if (command == null || command.referenceType() == null || command.referenceId() == null
				|| command.correlationId() == null) {
			throw new PaymentValidationException("Payment reference and correlation ids are required");
		}
	}

	private static PaymentView view(Payment payment) {
		return new PaymentView(payment.id(), payment.referenceType(), payment.referenceId(),
				payment.provider(), payment.status(), payment.amount(), payment.currency(),
				payment.failureCode() == null ? null : payment.failureCode().name(),
				payment.createdAt(), payment.updatedAt(), payment.version());
	}
}
