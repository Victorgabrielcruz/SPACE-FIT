package com.spacefit.payment.domain.payment;

import com.spacefit.payment.PaymentProviderType;
import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.PaymentStatus;
import com.spacefit.payment.domain.PaymentTransitionException;
import com.spacefit.payment.domain.PaymentValidationException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.UnaryOperator;

/** Payment aggregate root. References are identifiers, never Order or Sales entities. */
public final class Payment {

	private final UUID id;
	private final PaymentReferenceType referenceType;
	private final UUID referenceId;
	private final PaymentProviderType provider;
	private final PaymentAmount amount;
	private PaymentStatus status;
	private PaymentFailureCode failureCode;
	private final Instant createdAt;
	private Instant updatedAt;
	private final long version;
	private final List<PaymentAttempt> attempts;

	private Payment(UUID id, PaymentReferenceType referenceType, UUID referenceId,
			PaymentProviderType provider, PaymentAmount amount, PaymentStatus status,
			PaymentFailureCode failureCode, Instant createdAt, Instant updatedAt, long version,
			List<PaymentAttempt> attempts) {
		this.id = required(id, "Payment id");
		this.referenceType = required(referenceType, "Payment reference type");
		this.referenceId = required(referenceId, "Payment reference id");
		this.provider = required(provider, "Payment provider");
		this.amount = required(amount, "Payment amount");
		this.status = required(status, "Payment status");
		this.failureCode = failureCode;
		this.createdAt = required(createdAt, "Payment creation timestamp");
		this.updatedAt = required(updatedAt, "Payment update timestamp");
		if (updatedAt.isBefore(createdAt)) {
			throw new PaymentValidationException("Payment update timestamp cannot precede creation");
		}
		if (version < 0) {
			throw new PaymentValidationException("Payment version cannot be negative");
		}
		this.version = version;
		this.attempts = new ArrayList<>(required(attempts, "Payment attempts"));
		validateAttempts();
		if (status == PaymentStatus.REJECTED && failureCode == null
				|| status != PaymentStatus.REJECTED && failureCode != null) {
			throw new PaymentValidationException("Payment status and failure code are inconsistent");
		}
	}

	public static Payment create(UUID id, PaymentReferenceType referenceType, UUID referenceId,
			PaymentProviderType provider, BigDecimal amount, Instant now) {
		return new Payment(id, referenceType, referenceId, provider, new PaymentAmount(amount),
				PaymentStatus.PENDING, null, now, now, 0, List.of());
	}

	/** Restores a persisted aggregate while rechecking its invariants. */
	public static Payment restore(UUID id, PaymentReferenceType referenceType, UUID referenceId,
			PaymentProviderType provider, PaymentStatus status, BigDecimal amount, String currency,
			PaymentFailureCode failureCode, Instant createdAt, Instant updatedAt, long version) {
		if (!PaymentAmount.CURRENCY.equals(currency)) {
			throw new PaymentValidationException("Payment currency must be BRL");
		}
		return new Payment(id, referenceType, referenceId, provider, new PaymentAmount(amount),
				status, failureCode, createdAt, updatedAt, version, List.of());
	}

	/** Restores the root and all attempts together so cross-attempt invariants are checked. */
	public static Payment restore(UUID id, PaymentReferenceType referenceType, UUID referenceId,
			PaymentProviderType provider, PaymentStatus status, BigDecimal amount, String currency,
			PaymentFailureCode failureCode, Instant createdAt, Instant updatedAt, long version,
			List<PaymentAttempt> attempts) {
		if (!PaymentAmount.CURRENCY.equals(currency)) {
			throw new PaymentValidationException("Payment currency must be BRL");
		}
		return new Payment(id, referenceType, referenceId, provider, new PaymentAmount(amount),
				status, failureCode, createdAt, updatedAt, version, attempts);
	}

	/** Replays the same client request; a new request is accepted only after a terminal attempt. */
	public PaymentAttempt queueAttempt(UUID attemptId, UUID clientRequestId, PaymentMethod method, Instant now) {
		required(clientRequestId, "Attempt client request id");
		required(method, "Attempt method");
		for (PaymentAttempt attempt : attempts) {
			if (attempt.clientRequestId().equals(clientRequestId)) {
				if (attempt.method() != method) {
					throw new PaymentTransitionException("Client request id already belongs to another method");
				}
				return attempt;
			}
		}
		requirePending("queued");
		validateMethod(method);
		if (attempts.stream().anyMatch(a -> a.id().equals(attemptId))) {
			throw new PaymentTransitionException("Attempt id already belongs to another request");
		}
		if (attempts.stream().anyMatch(a -> a.status().isActive())) {
			throw new PaymentTransitionException("An active attempt must finish before another is queued");
		}
		PaymentAttempt attempt = PaymentAttempt.queue(attemptId, id, clientRequestId, method, now);
		transitionAt(now);
		attempts.add(attempt);
		return attempt;
	}

	public PaymentAttempt startAttemptProcessing(UUID attemptId, Instant now) {
		return changeAttempt(attemptId, attempt -> attempt.startProcessing(now));
	}

	public PaymentAttempt markAttemptPendingProvider(UUID attemptId, String externalOrderId,
			String externalPaymentId, Instant expiresAt, Instant now) {
		return changeAttempt(attemptId, attempt -> attempt.pendingProvider(externalOrderId,
				externalPaymentId, expiresAt, now));
	}

	public PaymentAttempt markAttemptRetryableError(UUID attemptId, Instant now) {
		return changeAttempt(attemptId, attempt -> attempt.retryableError(now));
	}

	public PaymentAttempt requeueAttempt(UUID attemptId, Instant now) {
		return changeAttempt(attemptId, attempt -> attempt.requeue(now));
	}

	/** A commercial refusal ends only this attempt; the Payment remains pending for another method. */
	public PaymentAttempt rejectAttempt(UUID attemptId, PaymentFailureCode code,
			String externalOrderId, String externalPaymentId, Instant now) {
		return changeAttempt(attemptId, attempt -> attempt.reject(code, externalOrderId,
				externalPaymentId, now));
	}

	public PaymentAttempt approveAttempt(UUID attemptId, String externalOrderId,
			String externalPaymentId, Instant now) {
		PaymentAttempt attempt = findAttempt(attemptId);
		PaymentAttempt approved = attempt.approve(externalOrderId, externalPaymentId, now);
		if (approved == attempt) return attempt;
		requirePending("approved by attempt");
		if (now.isBefore(updatedAt)) {
			throw new PaymentValidationException("Payment transition timestamp cannot precede last update");
		}
		checkExternalOrderId(approved, attemptId);
		replaceAttempt(approved);
		approve(now);
		return approved;
	}

	public PaymentAttempt cancelAttempt(UUID attemptId, Instant now) {
		return changeAttempt(attemptId, attempt -> attempt.cancel(now));
	}

	public PaymentAttempt cancelAttemptAtProvider(UUID attemptId, String externalOrderId,
			String externalPaymentId, Instant now) {
		return changeAttempt(attemptId,
				attempt -> attempt.cancelAtProvider(externalOrderId, externalPaymentId, now));
	}

	private PaymentAttempt changeAttempt(UUID attemptId, UnaryOperator<PaymentAttempt> change) {
		PaymentAttempt current = findAttempt(attemptId);
		PaymentAttempt changed = change.apply(current);
		if (changed == current) return current;
		requirePending("updated by attempt");
		checkExternalOrderId(changed, attemptId);
		transitionAt(changed.updatedAt());
		replaceAttempt(changed);
		return changed;
	}

	private PaymentAttempt findAttempt(UUID attemptId) {
		return attempts.stream().filter(a -> a.id().equals(attemptId)).findFirst()
				.orElseThrow(() -> new PaymentValidationException("Attempt does not belong to Payment"));
	}

	private void replaceAttempt(PaymentAttempt attempt) {
		for (int index = 0; index < attempts.size(); index++) {
			if (attempts.get(index).id().equals(attempt.id())) {
				attempts.set(index, attempt);
				return;
			}
		}
		throw new PaymentValidationException("Attempt does not belong to Payment");
	}

	private void validateMethod(PaymentMethod method) {
		if (provider == PaymentProviderType.FAKE && method != PaymentMethod.FAKE
				|| provider == PaymentProviderType.MERCADO_PAGO && method == PaymentMethod.FAKE
				|| referenceType == PaymentReferenceType.COUNTER_SALE && method != PaymentMethod.FAKE) {
			throw new PaymentValidationException("Attempt method is incompatible with Payment provider/reference");
		}
	}

	private void validateAttempts() {
		Set<UUID> ids = new HashSet<>();
		Set<UUID> requestIds = new HashSet<>();
		Set<String> orderIds = new HashSet<>();
		int active = 0;
		int approved = 0;
		for (PaymentAttempt attempt : attempts) {
			required(attempt, "Payment attempt");
			if (!id.equals(attempt.paymentId()) || !ids.add(attempt.id())
					|| !requestIds.add(attempt.clientRequestId())) {
				throw new PaymentValidationException("Payment attempts have invalid ownership or duplicate ids");
			}
			validateMethod(attempt.method());
			if (attempt.externalOrderId() != null && !orderIds.add(attempt.externalOrderId())) {
				throw new PaymentValidationException("External order id is duplicated within Payment");
			}
			if (attempt.createdAt().isBefore(createdAt) || attempt.updatedAt().isAfter(updatedAt)) {
				throw new PaymentValidationException("Attempt timestamps are outside Payment timestamps");
			}
			if (attempt.status().isActive()) active++;
			if (attempt.status() == PaymentAttemptStatus.APPROVED) approved++;
		}
		if (active > 1 || approved > 1 || approved == 1 && status != PaymentStatus.APPROVED
				|| status != PaymentStatus.PENDING && active > 0) {
			throw new PaymentValidationException("Payment and attempt states are inconsistent");
		}
	}

	private void checkExternalOrderId(PaymentAttempt candidate, UUID attemptId) {
		if (candidate.externalOrderId() != null && attempts.stream().anyMatch(a ->
				!a.id().equals(attemptId) && candidate.externalOrderId().equals(a.externalOrderId()))) {
			throw new PaymentTransitionException("External order id already belongs to another attempt");
		}
	}

	/** Returns true only when the payment actually changes state. */
	public boolean approve(Instant now) {
		if (status == PaymentStatus.APPROVED) {
			return false;
		}
		requirePending("approved");
		requireNoActiveAttempts();
		transitionAt(now);
		status = PaymentStatus.APPROVED;
		return true;
	}

	/** A terminal rejection requires a safe, allowlisted reason. */
	public boolean reject(PaymentFailureCode code, Instant now) {
		required(code, "Payment failure code");
		if (status == PaymentStatus.REJECTED && failureCode == code) {
			return false;
		}
		requirePending("rejected");
		requireNoActiveAttempts();
		transitionAt(now);
		status = PaymentStatus.REJECTED;
		failureCode = code;
		return true;
	}

	/** A queued request can be stopped locally; a request that may have reached a provider must be reconciled first. */
	public boolean cancelPending(Instant now) {
		if (status == PaymentStatus.CANCELLED) {
			return false;
		}
		requirePending("cancelled");
		if (attempts.stream().anyMatch(a -> a.status().isActive() && !a.canCancelLocally())) {
			throw new PaymentTransitionException("An attempt that may have reached the provider must be reconciled before cancellation");
		}
		transitionAt(now);
		for (int index = 0; index < attempts.size(); index++) {
			PaymentAttempt attempt = attempts.get(index);
			if (attempt.status() == PaymentAttemptStatus.QUEUED) {
				attempts.set(index, attempt.cancel(now));
			}
		}
		status = PaymentStatus.CANCELLED;
		return true;
	}

	private void requirePending(String action) {
		if (status != PaymentStatus.PENDING) {
			throw new PaymentTransitionException("Payment in state " + status + " cannot be " + action);
		}
	}

	private void requireNoActiveAttempts() {
		if (attempts.stream().anyMatch(a -> a.status().isActive())) {
			throw new PaymentTransitionException("An active attempt must finish before Payment closes");
		}
	}

	private void transitionAt(Instant now) {
		required(now, "Payment transition timestamp");
		if (now.isBefore(updatedAt)) {
			throw new PaymentValidationException("Payment transition timestamp cannot precede last update");
		}
		updatedAt = now;
	}

	private static <T> T required(T value, String field) {
		if (value == null) {
			throw new PaymentValidationException(field + " is required");
		}
		return value;
	}

	public UUID id() { return id; }
	public PaymentReferenceType referenceType() { return referenceType; }
	public UUID referenceId() { return referenceId; }
	public PaymentProviderType provider() { return provider; }
	public PaymentStatus status() { return status; }
	public BigDecimal amount() { return amount.value(); }
	public String currency() { return amount.currency(); }
	public PaymentFailureCode failureCode() { return failureCode; }
	public Instant createdAt() { return createdAt; }
	public Instant updatedAt() { return updatedAt; }
	public long version() { return version; }
	public List<PaymentAttempt> attempts() { return List.copyOf(attempts); }
}
