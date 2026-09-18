package com.spacefit.payment.application;

import com.spacefit.payment.PaymentAttemptRequestedPayload;
import com.spacefit.payment.PaymentProviderType;
import com.spacefit.payment.PixInstructionsView;
import com.spacefit.payment.application.port.PaymentEventPublisher;
import com.spacefit.payment.application.port.AttemptInstructionStore;
import com.spacefit.payment.application.port.PaymentProvider;
import com.spacefit.payment.application.port.PixInstructionStore;
import com.spacefit.payment.application.port.PaymentRepository;
import com.spacefit.payment.application.port.ProviderPaymentCommand;
import com.spacefit.payment.application.port.ProviderResult;
import com.spacefit.payment.application.port.ProviderResultStatus;
import com.spacefit.payment.domain.PaymentTransitionException;
import com.spacefit.payment.domain.PaymentValidationException;
import com.spacefit.payment.domain.payment.Payment;
import com.spacefit.payment.domain.payment.PaymentAttempt;
import com.spacefit.payment.domain.payment.PaymentAttemptStatus;
import com.spacefit.payment.domain.payment.PaymentFailureCode;
import com.spacefit.payment.events.PaymentApprovedEvent;
import com.spacefit.payment.infrastructure.provider.mercadopago.MercadoPagoCardOrderClient;
import com.spacefit.payment.infrastructure.provider.mercadopago.MercadoPagoPixOrderClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.util.UUID;
import java.util.Arrays;

/** Queued processor. State transitions commit separately from the provider call. */
@Service
public class ProcessQueuedPaymentAttempt {
	private final PaymentRepository payments;
	private final PaymentEventPublisher events;
	private final PaymentProvider fakeProvider;
	private final AttemptInstructionStore instructions;
	private final MercadoPagoCardOrderClient cardOrders;
	private final MercadoPagoPixOrderClient pixOrders;
	private final PixInstructionStore pixInstructions;
	private final Clock clock;
	private final TransactionTemplate writeTransaction;
	private final TransactionTemplate providerCall;

	@Autowired
	public ProcessQueuedPaymentAttempt(PaymentRepository payments, PaymentEventPublisher events,
			@Qualifier("fakePaymentProvider") PaymentProvider fakeProvider,
			AttemptInstructionStore instructions, MercadoPagoCardOrderClient cardOrders,
			MercadoPagoPixOrderClient pixOrders, PixInstructionStore pixInstructions,
			Clock clock, PlatformTransactionManager transactionManager) {
		this.payments = payments;
		this.events = events;
		this.fakeProvider = fakeProvider;
		this.instructions = instructions;
		this.cardOrders = cardOrders;
		this.pixOrders = pixOrders;
		this.pixInstructions = pixInstructions;
		this.clock = clock;
		this.writeTransaction = new TransactionTemplate(transactionManager);
		this.writeTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
		this.providerCall = new TransactionTemplate(transactionManager);
		this.providerCall.setPropagationBehavior(TransactionDefinition.PROPAGATION_NOT_SUPPORTED);
	}

	/** Compatibility constructor for Fake-only unit/integration tests. */
	public ProcessQueuedPaymentAttempt(PaymentRepository payments, PaymentEventPublisher events,
			PaymentProvider fakeProvider, Clock clock, PlatformTransactionManager transactionManager) {
		this(payments, events, fakeProvider, null, null, null, null, clock, transactionManager);
	}

	/** Fake technical failures can be redelivered; ambiguous remote results go to reconciliation. */
	public boolean process(PaymentAttemptRequestedPayload payload, UUID correlationId) {
		if (payload == null || correlationId == null) {
			throw new PaymentValidationException("Payment attempt payload and correlation id are required");
		}
		ProviderPaymentCommand command = writeTransaction.execute(status -> begin(payload, correlationId));
		if (command == null) return true;
		ProviderOutcome outcome;
		try {
			outcome = providerCall.execute(status -> processAtProvider(payload, command));
		} catch (PaymentProviderTemporaryException | PaymentValidationException temporary) {
			writeTransaction.executeWithoutResult(status -> markRetryable(payload));
			return payload.provider() == PaymentProviderType.MERCADO_PAGO;
		}
		if (outcome == null) throw new IllegalStateException("Payment provider returned no result");
		writeTransaction.executeWithoutResult(status -> finish(payload, correlationId, outcome));
		return true;
	}

	private ProviderOutcome processAtProvider(PaymentAttemptRequestedPayload payload,
			ProviderPaymentCommand command) {
		if (payload.provider() == PaymentProviderType.FAKE) {
			return new ProviderOutcome(fakeProvider.process(command), null);
		}
		if (instructions == null) {
			throw new IllegalStateException("Mercado Pago processor is unavailable");
		}
		byte[] instruction = instructions.read(command.idempotencyKey()).orElse(null);
		if (instruction == null) {
			// begin() only permits a first submission for Mercado Pago. No provider POST
			// happened, so an expired or absent instruction can be closed locally.
			return new ProviderOutcome(new ProviderResult(ProviderResultStatus.REJECTED,
					null, null, PaymentFailureCode.EXPIRED, null), null);
		}
		try {
			if (command.method() == com.spacefit.payment.domain.payment.PaymentMethod.PIX) {
				if (pixOrders == null || pixInstructions == null) {
					throw new IllegalStateException("Mercado Pago Pix processor is unavailable");
				}
				var created = pixOrders.create(command, instruction, payload.requestedAt());
				return new ProviderOutcome(created.result(), created.instructions());
			}
			if (cardOrders == null) {
				throw new IllegalStateException("Mercado Pago card processor is unavailable");
			}
			return new ProviderOutcome(cardOrders.create(command, instruction), null);
		} finally {
			Arrays.fill(instruction, (byte) 0);
		}
	}

	private ProviderPaymentCommand begin(PaymentAttemptRequestedPayload payload, UUID correlationId) {
		Payment payment = locked(payload.paymentId());
		PaymentAttempt attempt = matchingAttempt(payment, payload);
		if (attempt.status() == PaymentAttemptStatus.APPROVED
				|| attempt.status() == PaymentAttemptStatus.REJECTED
				|| attempt.status() == PaymentAttemptStatus.CANCELLED
				|| attempt.status() == PaymentAttemptStatus.PENDING_PROVIDER) return null;
		// A remote POST may have reached Mercado Pago before a timeout or worker crash.
		// Only a never-started attempt is safe to submit; recovery queries the Orders API.
		if (payload.provider() == PaymentProviderType.MERCADO_PAGO
				&& (attempt.status() != PaymentAttemptStatus.QUEUED || attempt.version() != 0)) return null;
		if (attempt.status() == PaymentAttemptStatus.RETRYABLE_ERROR) {
			payment.requeueAttempt(attempt.id(), clock.instant());
		}
		if (attempt.status() != PaymentAttemptStatus.PROCESSING) {
			payment.startAttemptProcessing(attempt.id(), clock.instant());
			payments.save(payment);
		}
		return new ProviderPaymentCommand(attempt.id(), payment.id(), payment.referenceType(),
				payment.referenceId(), payment.amount(), payment.currency(), correlationId, attempt.method());
	}

	private void markRetryable(PaymentAttemptRequestedPayload payload) {
		Payment payment = locked(payload.paymentId());
		PaymentAttempt attempt = matchingAttempt(payment, payload);
		if (attempt.status() == PaymentAttemptStatus.PROCESSING) {
			payment.markAttemptRetryableError(attempt.id(), clock.instant());
			payments.save(payment);
		}
	}

	private void finish(PaymentAttemptRequestedPayload payload, UUID correlationId,
			ProviderOutcome outcome) {
		Payment payment = locked(payload.paymentId());
		PaymentAttempt attempt = matchingAttempt(payment, payload);
		ProviderResult result = outcome.result();
		if (attempt.status() == PaymentAttemptStatus.APPROVED
				|| attempt.status() == PaymentAttemptStatus.REJECTED) return;
		if (attempt.status() != PaymentAttemptStatus.PROCESSING) {
			throw new PaymentTransitionException("Attempt changed while provider result was pending");
		}
		switch (result.status()) {
			case APPROVED -> {
				payment.approveAttempt(attempt.id(), result.externalOrderId(),
						result.externalPaymentId(), clock.instant());
				payment = payments.save(payment);
				events.publish(PaymentApprovedEvent.from(payment, result.externalPaymentId(),
						UUID.randomUUID(), correlationId));
			}
			case REJECTED -> {
				payment.rejectAttempt(attempt.id(), result.failureCode(), result.externalOrderId(),
						result.externalPaymentId(), clock.instant());
				payments.save(payment);
			}
			case PENDING -> {
				payment.markAttemptPendingProvider(attempt.id(), result.externalOrderId(),
						result.externalPaymentId(), result.providerExpiresAt(), clock.instant());
				payments.save(payment);
				if (outcome.pixInstructions() != null) {
					pixInstructions.save(outcome.pixInstructions());
				}
			}
		}
		if (payment.provider() == PaymentProviderType.MERCADO_PAGO) instructions.delete(attempt.id());
	}

	private record ProviderOutcome(ProviderResult result, PixInstructionsView pixInstructions) { }

	private Payment locked(UUID paymentId) {
		return payments.findByIdForUpdate(paymentId)
				.orElseThrow(() -> new PaymentNotFoundException(paymentId));
	}

	private static PaymentAttempt matchingAttempt(Payment payment, PaymentAttemptRequestedPayload payload) {
		PaymentAttempt attempt = payment.attempts().stream()
				.filter(candidate -> candidate.id().equals(payload.attemptId()))
				.findFirst().orElseThrow(() -> new PaymentValidationException("Attempt does not belong to Payment"));
		if (payment.provider() != payload.provider() || attempt.method() != payload.method()) {
			throw new PaymentValidationException("Payment attempt message does not match the aggregate");
		}
		return attempt;
	}
}
