package com.spacefit.payment.application;

import com.spacefit.payment.CreatePendingPaymentCommand;
import com.spacefit.payment.CreateCounterSalePaymentCommand;
import com.spacefit.payment.PaymentApi;
import com.spacefit.payment.PaymentAttemptAcceptedView;
import com.spacefit.payment.PaymentAttemptMethod;
import com.spacefit.payment.PaymentAttemptMessageTypes;
import com.spacefit.payment.PaymentAttemptRequestedPayload;
import com.spacefit.payment.PaymentAttemptState;
import com.spacefit.payment.PaymentProviderType;
import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.PaymentStatus;
import com.spacefit.payment.PaymentView;
import com.spacefit.payment.QueuePaymentAttemptCommand;
import com.spacefit.payment.application.port.AttemptInstructionStore;
import com.spacefit.payment.application.port.PaymentIdGenerator;
import com.spacefit.payment.application.port.PaymentEventPublisher;
import com.spacefit.payment.application.port.PaymentProvider;
import com.spacefit.payment.application.port.PaymentProviderResolver;
import com.spacefit.payment.application.port.PaymentRepository;
import com.spacefit.payment.application.port.ProviderPaymentCommand;
import com.spacefit.payment.application.port.ProviderResult;
import com.spacefit.payment.application.port.ProviderResultStatus;
import com.spacefit.payment.domain.payment.PaymentMethod;
import com.spacefit.payment.domain.PaymentValidationException;
import com.spacefit.payment.domain.payment.Payment;
import com.spacefit.payment.domain.payment.PaymentAmount;
import com.spacefit.payment.domain.payment.PaymentAttempt;
import com.spacefit.payment.events.PaymentApprovedEvent;
import com.spacefit.payment.events.PaymentCancelledEvent;
import com.spacefit.payment.events.PaymentCreatedEvent;
import com.spacefit.payment.events.PaymentRejectedEvent;
import com.spacefit.messaging.BusinessMessagePublisher;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.UUID;

@Service
public class PaymentApplicationService implements PaymentApi {
	private final PaymentRepository payments;
	private final PaymentProviderResolver providerResolver;
	private final PaymentIdGenerator ids;
	private final PaymentEventPublisher events;
	private final PaymentProvider fakeProvider;
	private final AttemptInstructionStore instructions;
	private final BusinessMessagePublisher messages;
	private final Clock clock;

	public PaymentApplicationService(PaymentRepository payments, PaymentProviderResolver providerResolver,
			PaymentIdGenerator ids, PaymentEventPublisher events,
			@Qualifier("fakePaymentProvider") PaymentProvider fakeProvider,
			AttemptInstructionStore instructions, BusinessMessagePublisher messages, Clock clock) {
		this.payments = payments;
		this.providerResolver = providerResolver;
		this.ids = ids;
		this.events = events;
		this.fakeProvider = fakeProvider;
		this.instructions = instructions;
		this.messages = messages;
		this.clock = clock;
	}

	@Override
	@Transactional
	public PaymentAttemptAcceptedView queueAttempt(QueuePaymentAttemptCommand command) {
		if (command == null || command.paymentId() == null || command.referenceId() == null
				|| command.clientRequestId() == null || command.method() == null
				|| command.correlationId() == null) {
			throw new PaymentValidationException("Payment attempt ids, method and correlation id are required");
		}
		byte[] providerInstruction = command.providerInstruction();
		try {
			if (providerInstruction != null && providerInstruction.length > 4096) {
				throw new PaymentValidationException("Provider instruction exceeds 4096 bytes");
			}
			Payment payment = payments.findByIdForUpdate(command.paymentId())
					.orElseThrow(() -> new PaymentNotFoundException(command.paymentId()));
			if (payment.referenceType() != PaymentReferenceType.ORDER
					|| !payment.referenceId().equals(command.referenceId())) {
				throw new PaymentReferenceConflictException(payment.referenceType(), command.referenceId());
			}
			for (PaymentAttempt attempt : payment.attempts()) {
				if (attempt.clientRequestId().equals(command.clientRequestId())) {
					PaymentAttempt replay = payment.queueAttempt(attempt.id(), command.clientRequestId(),
							PaymentMethod.valueOf(command.method().name()), clock.instant());
					return accepted(payment, replay);
				}
			}
			if (payment.provider() == PaymentProviderType.MERCADO_PAGO
					&& (providerInstruction == null || providerInstruction.length == 0)) {
				throw new PaymentValidationException("Mercado Pago attempt requires ephemeral provider instruction");
			}
			if (payment.provider() == PaymentProviderType.FAKE
					&& providerInstruction != null && providerInstruction.length != 0) {
				throw new PaymentValidationException("Fake attempt does not accept provider instruction");
			}
			Instant now = clock.instant();
			PaymentAttempt attempt = payment.queueAttempt(ids.generate(), command.clientRequestId(),
					PaymentMethod.valueOf(command.method().name()), now);
			payments.save(payment);
			if (payment.provider() == PaymentProviderType.MERCADO_PAGO) {
				instructions.store(attempt.id(), providerInstruction, now.plus(Duration.ofMinutes(15)));
			}
			messages.publish(PaymentAttemptMessageTypes.ATTEMPT_REQUESTED,
					PaymentAttemptMessageTypes.VERSION, command.correlationId(), attempt.id(),
					new PaymentAttemptRequestedPayload(attempt.id(), payment.id(), payment.provider(),
							attempt.method(), attempt.createdAt()));
			return accepted(payment, attempt);
		} finally {
			if (providerInstruction != null) Arrays.fill(providerInstruction, (byte) 0);
			command.eraseProviderInstruction();
		}
	}

	private static PaymentAttemptAcceptedView accepted(Payment payment, PaymentAttempt attempt) {
		return new PaymentAttemptAcceptedView(payment.id(), attempt.id(),
				PaymentAttemptMethod.valueOf(attempt.method().name()),
				PaymentAttemptState.valueOf(attempt.status().name()),
				"/api/v1/orders/" + payment.referenceId());
	}

	@Override
	@Transactional
	public PaymentView createAndProcessCounterSale(CreateCounterSalePaymentCommand command) {
		if (command == null || command.referenceId() == null || command.correlationId() == null) {
			throw new PaymentValidationException("CounterSale reference and correlation ids are required");
		}
		PaymentAmount amount = new PaymentAmount(command.amount());
		payments.lockReferenceForCreate(PaymentReferenceType.COUNTER_SALE, command.referenceId());
		Payment payment = payments.findByReference(PaymentReferenceType.COUNTER_SALE, command.referenceId())
				.orElse(null);
		if (payment == null) {
			payment = payments.save(Payment.create(ids.generate(), PaymentReferenceType.COUNTER_SALE,
					command.referenceId(), PaymentProviderType.FAKE, amount.value(), clock.instant()));
			events.publish(PaymentCreatedEvent.from(payment, UUID.randomUUID(), command.correlationId()));
		} else {
			if (payment.amount().compareTo(amount.value()) != 0 || payment.provider() != PaymentProviderType.FAKE) {
				throw new PaymentReferenceConflictException(PaymentReferenceType.COUNTER_SALE, command.referenceId());
			}
			if (payment.status() != PaymentStatus.PENDING) return view(payment);
		}
		ProviderResult result;
		try {
			result = fakeProvider.process(new ProviderPaymentCommand(payment.id(), payment.id(),
					PaymentReferenceType.COUNTER_SALE, command.referenceId(), amount.value(),
					amount.currency(), command.correlationId(), PaymentMethod.FAKE));
		} catch (PaymentProviderTemporaryException exception) {
			return view(payment);
		}
		if (result.status() == ProviderResultStatus.APPROVED) {
			payment.approve(clock.instant());
			payment = payments.save(payment);
			events.publish(PaymentApprovedEvent.from(payment, result.externalPaymentId(),
					UUID.randomUUID(), command.correlationId()));
		} else if (result.status() == ProviderResultStatus.REJECTED) {
			payment.reject(result.failureCode(), clock.instant());
			payment = payments.save(payment);
			events.publish(PaymentRejectedEvent.from(payment, UUID.randomUUID(), command.correlationId()));
		} else {
			throw new IllegalStateException("Fake provider returned an unsupported pending result");
		}
		return view(payment);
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
				.orElseGet(() -> {
					Payment created = payments.save(Payment.create(ids.generate(), command.referenceType(),
							command.referenceId(), providerForNewPayment(command.referenceType()),
							amount.value(), clock.instant()));
					events.publish(PaymentCreatedEvent.from(created, UUID.randomUUID(), command.correlationId()));
					return view(created);
				});
	}

	private PaymentProviderType providerForNewPayment(PaymentReferenceType type) {
		return type == PaymentReferenceType.COUNTER_SALE
				? PaymentProviderType.FAKE : providerResolver.resolve(type);
	}

	@Override
	@Transactional
	public PaymentView cancelPending(UUID paymentId, UUID referenceId) {
		return cancelPending(paymentId, referenceId, paymentId);
	}

	@Override
	@Transactional
	public PaymentView cancelPending(UUID paymentId, UUID referenceId, UUID correlationId) {
		if (paymentId == null || referenceId == null || correlationId == null) {
			throw new PaymentValidationException("Payment, reference and correlation ids are required");
		}
		Payment payment = payments.findByIdForUpdate(paymentId)
				.orElseThrow(() -> new PaymentNotFoundException(paymentId));
		if (!payment.referenceId().equals(referenceId)) {
			throw new PaymentReferenceConflictException(payment.referenceType(), referenceId);
		}
		if (!payment.cancelPending(clock.instant())) return view(payment);
		payment = payments.save(payment);
		events.publish(PaymentCancelledEvent.from(payment, UUID.randomUUID(), correlationId));
		return view(payment);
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
