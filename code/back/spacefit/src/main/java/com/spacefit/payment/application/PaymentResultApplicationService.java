package com.spacefit.payment.application;

import com.spacefit.payment.application.port.PaymentEventPublisher;
import com.spacefit.payment.application.port.PaymentRepository;
import com.spacefit.payment.application.port.PaymentAttemptRepository;
import com.spacefit.payment.application.port.ProviderOrderSnapshot;
import com.spacefit.payment.PaymentProviderType;
import com.spacefit.payment.PaymentStatus;
import com.spacefit.payment.domain.PaymentValidationException;
import com.spacefit.payment.domain.payment.Payment;
import com.spacefit.payment.domain.payment.PaymentAttempt;
import com.spacefit.payment.domain.payment.PaymentFailureCode;
import com.spacefit.payment.domain.payment.PaymentAttemptStatus;
import com.spacefit.payment.domain.payment.PaymentMethod;
import com.spacefit.payment.events.PaymentApprovedEvent;
import com.spacefit.payment.events.PaymentRejectedEvent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.UUID;

/** Terminal transitions for trusted processing flows. No customer-facing endpoint exposes these methods. */
@Service
public class PaymentResultApplicationService {
	private final PaymentRepository payments;
	private final PaymentAttemptRepository attempts;
	private final PaymentEventPublisher events;
	private final Clock clock;

	@Autowired
	public PaymentResultApplicationService(PaymentRepository payments, PaymentAttemptRepository attempts,
			PaymentEventPublisher events, Clock clock) {
		this.payments = payments;
		this.attempts = attempts;
		this.events = events;
		this.clock = clock;
	}

	/** Compatibility constructor for Fake-only tests. */
	public PaymentResultApplicationService(PaymentRepository payments, PaymentEventPublisher events, Clock clock) {
		this(payments, null, events, clock);
	}

	/** Returns false when the local worker or provider has not reached a safe, final state yet. */
	@Transactional
	public boolean reconcileOrder(ProviderOrderSnapshot order, UUID correlationId) {
		if (order == null || correlationId == null || order.attemptId() == null) return false;
		PaymentAttempt indexed = attempts.findById(order.attemptId()).orElse(null);
		if (indexed == null) return false;
		Payment payment = locked(indexed.paymentId());
		PaymentAttempt attempt = payment.attempts().stream()
				.filter(candidate -> candidate.id().equals(order.attemptId())).findFirst().orElse(null);
		if (attempt == null || payment.provider() != PaymentProviderType.MERCADO_PAGO
				|| payment.amount().compareTo(order.amount()) != 0
				|| !payment.currency().equals(order.currency())
				|| attempt.externalOrderId() != null
					&& !attempt.externalOrderId().equals(order.orderId())
				|| attempt.externalPaymentId() != null && order.externalPaymentId() != null
					&& !attempt.externalPaymentId().equals(order.externalPaymentId())
				|| order.paymentMethodType() != null && !matchesMethod(attempt.method(), order.paymentMethodType())) {
			return false;
		}
		String paymentId = order.externalPaymentId() == null
				? attempt.externalPaymentId() : order.externalPaymentId();
		if (order.status() == ProviderOrderSnapshot.Status.UNSUPPORTED) return false;
		if (order.status() == ProviderOrderSnapshot.Status.PENDING) {
			if (attempt.status() == PaymentAttemptStatus.PENDING_PROVIDER) {
				return order.orderId().equals(attempt.externalOrderId());
			}
			if ((attempt.status() == PaymentAttemptStatus.RETRYABLE_ERROR
					|| attempt.status() == PaymentAttemptStatus.PROCESSING)
					&& payment.status() == PaymentStatus.PENDING) {
				payment.markAttemptPendingProvider(attempt.id(), order.orderId(), paymentId,
						attempt.providerExpiresAt(), clock.instant());
				payments.save(payment);
				return true;
			}
			return attempt.status() == PaymentAttemptStatus.APPROVED
					|| attempt.status() == PaymentAttemptStatus.REJECTED
					|| attempt.status() == PaymentAttemptStatus.CANCELLED;
		}
		if (attempt.status() == PaymentAttemptStatus.APPROVED) {
			return order.status() == ProviderOrderSnapshot.Status.APPROVED
					&& order.orderId().equals(attempt.externalOrderId())
					&& paymentId != null && paymentId.equals(attempt.externalPaymentId());
		}
		if (attempt.status() == PaymentAttemptStatus.REJECTED) {
			return (order.status() == ProviderOrderSnapshot.Status.REJECTED
					|| order.status() == ProviderOrderSnapshot.Status.EXPIRED)
					&& order.orderId().equals(attempt.externalOrderId());
		}
		if (attempt.status() == PaymentAttemptStatus.CANCELLED) {
			return order.status() == ProviderOrderSnapshot.Status.CANCELLED
					&& order.orderId().equals(attempt.externalOrderId());
		}
		if (payment.status() != PaymentStatus.PENDING || attempt.status() != PaymentAttemptStatus.PROCESSING
					&& attempt.status() != PaymentAttemptStatus.PENDING_PROVIDER
					&& attempt.status() != PaymentAttemptStatus.RETRYABLE_ERROR) return false;
		switch (order.status()) {
			case APPROVED -> {
				if (paymentId == null) return false;
				PaymentAttempt approved = payment.approveAttempt(attempt.id(), order.orderId(), paymentId,
						clock.instant());
				payments.save(payment);
				events.publish(PaymentApprovedEvent.from(payment, approved.externalPaymentId(),
						UUID.randomUUID(), correlationId));
			}
			case REJECTED, EXPIRED -> {
				payment.rejectAttempt(attempt.id(), order.status() == ProviderOrderSnapshot.Status.EXPIRED
						? PaymentFailureCode.EXPIRED : PaymentFailureCode.DECLINED,
						order.orderId(), paymentId, clock.instant());
				payments.save(payment);
			}
			case CANCELLED -> {
				payment.cancelAttemptAtProvider(attempt.id(), order.orderId(), paymentId, clock.instant());
				payments.save(payment);
			}
			default -> { return false; }
		}
		return true;
	}

	private static boolean matchesMethod(PaymentMethod method, String providerType) {
		return switch (method) {
			case PIX -> "bank_transfer".equals(providerType);
			case CREDIT_CARD -> "credit_card".equals(providerType);
			case DEBIT_CARD -> "debit_card".equals(providerType);
			case FAKE -> false;
		};
	}

	@Transactional
	public void approveAttempt(UUID paymentId, UUID attemptId, String externalOrderId,
			String externalPaymentId, UUID correlationId) {
		requireIds(paymentId, correlationId);
		if (attemptId == null) throw new PaymentValidationException("Attempt id is required");
		Payment payment = locked(paymentId);
		PaymentAttempt before = payment.attempts().stream().filter(a -> a.id().equals(attemptId)).findFirst()
				.orElseThrow(() -> new PaymentValidationException("Attempt does not belong to Payment"));
		PaymentAttempt result = payment.approveAttempt(attemptId, externalOrderId, externalPaymentId, clock.instant());
		if (result == before) return;
		payments.save(payment);
		events.publish(PaymentApprovedEvent.from(payment, result.externalPaymentId(),
				UUID.randomUUID(), correlationId));
	}

	/** Used by a synchronous trusted flow that has no PaymentAttempt. */
	@Transactional
	public void approvePayment(UUID paymentId, UUID correlationId) {
		requireIds(paymentId, correlationId);
		Payment payment = locked(paymentId);
		if (!payment.approve(clock.instant())) return;
		payments.save(payment);
		events.publish(PaymentApprovedEvent.from(payment, null, UUID.randomUUID(), correlationId));
	}

	/** A rejected attempt alone does not reject Payment; the checkout policy calls this when terminal. */
	@Transactional
	public void rejectPayment(UUID paymentId, PaymentFailureCode reasonCode, UUID correlationId) {
		requireIds(paymentId, correlationId);
		Payment payment = locked(paymentId);
		if (!payment.reject(reasonCode, clock.instant())) return;
		payments.save(payment);
		events.publish(PaymentRejectedEvent.from(payment, UUID.randomUUID(), correlationId));
	}

	private Payment locked(UUID paymentId) {
		return payments.findByIdForUpdate(paymentId)
				.orElseThrow(() -> new PaymentNotFoundException(paymentId));
	}

	private static void requireIds(UUID paymentId, UUID correlationId) {
		if (paymentId == null || correlationId == null) {
			throw new PaymentValidationException("Payment and correlation ids are required");
		}
	}
}
