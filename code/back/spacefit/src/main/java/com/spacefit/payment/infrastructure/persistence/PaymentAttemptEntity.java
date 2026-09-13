package com.spacefit.payment.infrastructure.persistence;

import com.spacefit.payment.domain.payment.PaymentAttempt;
import com.spacefit.payment.domain.payment.PaymentAttemptStatus;
import com.spacefit.payment.domain.payment.PaymentFailureCode;
import com.spacefit.payment.domain.payment.PaymentMethod;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payment_attempt", schema = "payment")
class PaymentAttemptEntity {
	@Id
	private UUID id;

	@Column(name = "payment_id", nullable = false, updatable = false)
	private UUID paymentId;

	@Column(name = "client_request_id", nullable = false, updatable = false)
	private UUID clientRequestId;

	@Enumerated(EnumType.STRING)
	@Column(name = "method", nullable = false, length = 20, updatable = false)
	private PaymentMethod method;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 20)
	private PaymentAttemptStatus status;

	@Column(name = "external_order_id", length = 128)
	private String externalOrderId;

	@Column(name = "external_payment_id", length = 128)
	private String externalPaymentId;

	@Enumerated(EnumType.STRING)
	@Column(name = "failure_code", length = 24)
	private PaymentFailureCode failureCode;

	@Column(name = "provider_expires_at")
	private Instant providerExpiresAt;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	/** Domain revision; writes are serialized by the Payment root lock. */
	@Column(name = "version", nullable = false)
	private long version;

	protected PaymentAttemptEntity() { }

	PaymentAttemptEntity(PaymentAttempt attempt) {
		this.id = attempt.id();
		this.paymentId = attempt.paymentId();
		this.clientRequestId = attempt.clientRequestId();
		this.method = attempt.method();
		this.createdAt = attempt.createdAt();
		apply(attempt);
	}

	void apply(PaymentAttempt attempt) {
		this.status = attempt.status();
		this.externalOrderId = attempt.externalOrderId();
		this.externalPaymentId = attempt.externalPaymentId();
		this.failureCode = attempt.failureCode();
		this.providerExpiresAt = attempt.providerExpiresAt();
		this.updatedAt = attempt.updatedAt();
		this.version = attempt.version();
	}

	UUID id() { return id; }
	UUID paymentId() { return paymentId; }
	UUID clientRequestId() { return clientRequestId; }
	PaymentMethod method() { return method; }
	PaymentAttemptStatus status() { return status; }
	String externalOrderId() { return externalOrderId; }
	String externalPaymentId() { return externalPaymentId; }
	PaymentFailureCode failureCode() { return failureCode; }
	Instant providerExpiresAt() { return providerExpiresAt; }
	Instant createdAt() { return createdAt; }
	Instant updatedAt() { return updatedAt; }
	long version() { return version; }
}
