package com.spacefit.payment.domain.payment;

import com.spacefit.payment.domain.PaymentTransitionException;
import com.spacefit.payment.domain.PaymentValidationException;

import java.time.Instant;
import java.util.UUID;

/** Immutable child of Payment. Provider credentials, card tokens and raw responses never belong here. */
public final class PaymentAttempt {

	private final UUID id;
	private final UUID paymentId;
	private final UUID clientRequestId;
	private final PaymentMethod method;
	private final PaymentAttemptStatus status;
	private final String externalOrderId;
	private final String externalPaymentId;
	private final PaymentFailureCode failureCode;
	private final Instant providerExpiresAt;
	private final Instant createdAt;
	private final Instant updatedAt;
	private final long version;

	private PaymentAttempt(UUID id, UUID paymentId, UUID clientRequestId, PaymentMethod method,
			PaymentAttemptStatus status, String externalOrderId, String externalPaymentId,
			PaymentFailureCode failureCode, Instant providerExpiresAt, Instant createdAt,
			Instant updatedAt, long version) {
		this.id = required(id, "Attempt id");
		this.paymentId = required(paymentId, "Attempt payment id");
		this.clientRequestId = required(clientRequestId, "Attempt client request id");
		this.method = required(method, "Attempt method");
		this.status = required(status, "Attempt status");
		this.externalOrderId = externalId(externalOrderId, "External order id");
		this.externalPaymentId = externalId(externalPaymentId, "External payment id");
		this.failureCode = failureCode;
		this.providerExpiresAt = providerExpiresAt;
		this.createdAt = required(createdAt, "Attempt creation timestamp");
		this.updatedAt = required(updatedAt, "Attempt update timestamp");
		if (updatedAt.isBefore(createdAt) || version < 0) {
			throw new PaymentValidationException("Attempt timestamp or version is invalid");
		}
		if (status == PaymentAttemptStatus.REJECTED && failureCode == null
				|| status != PaymentAttemptStatus.REJECTED && failureCode != null) {
			throw new PaymentValidationException("Attempt status and failure code are inconsistent");
		}
		if ((status == PaymentAttemptStatus.QUEUED || status == PaymentAttemptStatus.PROCESSING
				|| status == PaymentAttemptStatus.RETRYABLE_ERROR || status == PaymentAttemptStatus.CANCELLED)
				&& providerExpiresAt != null) {
			throw new PaymentValidationException("Attempt expiry requires a provider result");
		}
		this.version = version;
	}

	public static PaymentAttempt queue(UUID id, UUID paymentId, UUID clientRequestId,
			PaymentMethod method, Instant now) {
		return new PaymentAttempt(id, paymentId, clientRequestId, method, PaymentAttemptStatus.QUEUED,
				null, null, null, null, now, now, 0);
	}

	public static PaymentAttempt restore(UUID id, UUID paymentId, UUID clientRequestId,
			PaymentMethod method, PaymentAttemptStatus status, String externalOrderId,
			String externalPaymentId, PaymentFailureCode failureCode, Instant providerExpiresAt,
			Instant createdAt, Instant updatedAt, long version) {
		return new PaymentAttempt(id, paymentId, clientRequestId, method, status, externalOrderId,
				externalPaymentId, failureCode, providerExpiresAt, createdAt, updatedAt, version);
	}

	public PaymentAttempt startProcessing(Instant now) {
		if (status == PaymentAttemptStatus.PROCESSING) return this;
		requireStatus(PaymentAttemptStatus.QUEUED, "processed");
		return next(PaymentAttemptStatus.PROCESSING, externalOrderId, externalPaymentId, null, null, now);
	}

	public PaymentAttempt pendingProvider(String orderId, String paymentId, Instant expiresAt, Instant now) {
		if (status == PaymentAttemptStatus.PENDING_PROVIDER) {
			return sameResult(orderId, paymentId, null, expiresAt);
		}
		if (status != PaymentAttemptStatus.PROCESSING && status != PaymentAttemptStatus.RETRYABLE_ERROR) {
			throw new PaymentTransitionException("Attempt in state " + status + " cannot be marked pending at provider");
		}
		return next(PaymentAttemptStatus.PENDING_PROVIDER, orderId, paymentId, null, expiresAt, now);
	}

	public PaymentAttempt cancelAtProvider(String orderId, String paymentId, Instant now) {
		if (status == PaymentAttemptStatus.CANCELLED) return sameResult(orderId, paymentId, null, null);
		requireResultState("cancelled at provider");
		return next(PaymentAttemptStatus.CANCELLED, orderId, paymentId, null, null, now);
	}

	public PaymentAttempt approve(String orderId, String paymentId, Instant now) {
		if (status == PaymentAttemptStatus.APPROVED) return sameResult(orderId, paymentId, null, providerExpiresAt);
		requireResultState("approved");
		return next(PaymentAttemptStatus.APPROVED, orderId, paymentId, null, providerExpiresAt, now);
	}

	public PaymentAttempt reject(PaymentFailureCode code, String orderId, String paymentId, Instant now) {
		required(code, "Attempt failure code");
		if (status == PaymentAttemptStatus.REJECTED) return sameResult(orderId, paymentId, code, providerExpiresAt);
		requireResultState("rejected");
		return next(PaymentAttemptStatus.REJECTED, orderId, paymentId, code, providerExpiresAt, now);
	}

	public PaymentAttempt retryableError(Instant now) {
		if (status == PaymentAttemptStatus.RETRYABLE_ERROR) return this;
		requireStatus(PaymentAttemptStatus.PROCESSING, "marked retryable");
		return next(PaymentAttemptStatus.RETRYABLE_ERROR, externalOrderId, externalPaymentId, null, null, now);
	}

	public PaymentAttempt requeue(Instant now) {
		requireStatus(PaymentAttemptStatus.RETRYABLE_ERROR, "requeued");
		return next(PaymentAttemptStatus.QUEUED, externalOrderId, externalPaymentId, null, null, now);
	}

	public PaymentAttempt cancel(Instant now) {
		if (status == PaymentAttemptStatus.CANCELLED) return this;
		if (!canCancelLocally()) {
			throw new PaymentTransitionException("Attempt in state " + status + " cannot be cancelled locally");
		}
		return next(PaymentAttemptStatus.CANCELLED, externalOrderId, externalPaymentId, null, null, now);
	}

	/** A requeued technical retry is QUEUED again but may already have reached the provider. */
	public boolean canCancelLocally() {
		return status == PaymentAttemptStatus.QUEUED && version == 0;
	}

	private void requireResultState(String action) {
		if (status != PaymentAttemptStatus.PROCESSING && status != PaymentAttemptStatus.PENDING_PROVIDER
				&& status != PaymentAttemptStatus.RETRYABLE_ERROR) {
			throw new PaymentTransitionException("Attempt in state " + status + " cannot be " + action);
		}
	}

	private void requireStatus(PaymentAttemptStatus expected, String action) {
		if (status != expected) {
			throw new PaymentTransitionException("Attempt in state " + status + " cannot be " + action);
		}
	}

	private PaymentAttempt sameResult(String orderId, String paymentId, PaymentFailureCode code, Instant expiresAt) {
		if (!java.util.Objects.equals(externalOrderId, orderId)
				|| !java.util.Objects.equals(externalPaymentId, paymentId)
				|| failureCode != code || !java.util.Objects.equals(providerExpiresAt, expiresAt)) {
			throw new PaymentTransitionException("Conflicting result for attempt " + id);
		}
		return this;
	}

	private PaymentAttempt next(PaymentAttemptStatus nextStatus, String orderId, String paymentId,
			PaymentFailureCode code, Instant expiresAt, Instant now) {
		required(now, "Attempt transition timestamp");
		if (now.isBefore(updatedAt)) {
			throw new PaymentValidationException("Attempt transition timestamp cannot precede last update");
		}
		if (externalOrderId != null && !externalOrderId.equals(orderId)
				|| externalPaymentId != null && !externalPaymentId.equals(paymentId)) {
			throw new PaymentTransitionException("External ids cannot change for an attempt");
		}
		return new PaymentAttempt(id, this.paymentId, clientRequestId, method, nextStatus,
				orderId, paymentId, code, expiresAt, createdAt, now, version + 1);
	}

	private static String externalId(String value, String field) {
		if (value != null && (value.isBlank() || value.length() > 128)) {
			throw new PaymentValidationException(field + " must contain 1 to 128 characters");
		}
		return value;
	}

	private static <T> T required(T value, String field) {
		if (value == null) throw new PaymentValidationException(field + " is required");
		return value;
	}

	public UUID id() { return id; }
	public UUID paymentId() { return paymentId; }
	public UUID clientRequestId() { return clientRequestId; }
	public PaymentMethod method() { return method; }
	public PaymentAttemptStatus status() { return status; }
	public String externalOrderId() { return externalOrderId; }
	public String externalPaymentId() { return externalPaymentId; }
	public PaymentFailureCode failureCode() { return failureCode; }
	public Instant providerExpiresAt() { return providerExpiresAt; }
	public Instant createdAt() { return createdAt; }
	public Instant updatedAt() { return updatedAt; }
	public long version() { return version; }
}
