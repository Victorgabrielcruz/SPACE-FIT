package com.spacefit.payment.domain.payment;

import com.spacefit.payment.PaymentProviderType;
import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.PaymentStatus;
import com.spacefit.payment.domain.PaymentTransitionException;
import com.spacefit.payment.domain.PaymentValidationException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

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

	private Payment(UUID id, PaymentReferenceType referenceType, UUID referenceId,
			PaymentProviderType provider, PaymentAmount amount, PaymentStatus status,
			PaymentFailureCode failureCode, Instant createdAt, Instant updatedAt, long version) {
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
		if (status == PaymentStatus.REJECTED && failureCode == null
				|| status != PaymentStatus.REJECTED && failureCode != null) {
			throw new PaymentValidationException("Payment status and failure code are inconsistent");
		}
	}

	public static Payment create(UUID id, PaymentReferenceType referenceType, UUID referenceId,
			PaymentProviderType provider, BigDecimal amount, Instant now) {
		return new Payment(id, referenceType, referenceId, provider, new PaymentAmount(amount),
				PaymentStatus.PENDING, null, now, now, 0);
	}

	/** Restores a persisted aggregate while rechecking its invariants. */
	public static Payment restore(UUID id, PaymentReferenceType referenceType, UUID referenceId,
			PaymentProviderType provider, PaymentStatus status, BigDecimal amount, String currency,
			PaymentFailureCode failureCode, Instant createdAt, Instant updatedAt, long version) {
		if (!PaymentAmount.CURRENCY.equals(currency)) {
			throw new PaymentValidationException("Payment currency must be BRL");
		}
		return new Payment(id, referenceType, referenceId, provider, new PaymentAmount(amount),
				status, failureCode, createdAt, updatedAt, version);
	}

	/** Returns true only when the payment actually changes state. */
	public boolean approve(Instant now) {
		if (status == PaymentStatus.APPROVED) {
			return false;
		}
		requirePending("approved");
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
		transitionAt(now);
		status = PaymentStatus.REJECTED;
		failureCode = code;
		return true;
	}

	/** Cancellation is allowed only before a terminal result. */
	public boolean cancelPending(Instant now) {
		if (status == PaymentStatus.CANCELLED) {
			return false;
		}
		requirePending("cancelled");
		transitionAt(now);
		status = PaymentStatus.CANCELLED;
		return true;
	}

	private void requirePending(String action) {
		if (status != PaymentStatus.PENDING) {
			throw new PaymentTransitionException("Payment in state " + status + " cannot be " + action);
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
}
