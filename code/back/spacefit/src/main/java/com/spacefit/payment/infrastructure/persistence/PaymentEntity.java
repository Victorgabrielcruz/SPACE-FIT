package com.spacefit.payment.infrastructure.persistence;

import com.spacefit.payment.PaymentProviderType;
import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.PaymentStatus;
import com.spacefit.payment.domain.payment.Payment;
import com.spacefit.payment.domain.payment.PaymentFailureCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payment", schema = "payment")
class PaymentEntity {
	@Id
	private UUID id;

	@Enumerated(EnumType.STRING)
	@Column(name = "reference_type", nullable = false, length = 20)
	private PaymentReferenceType referenceType;

	@Column(name = "reference_id", nullable = false)
	private UUID referenceId;

	@Enumerated(EnumType.STRING)
	@Column(name = "provider", nullable = false, length = 20)
	private PaymentProviderType provider;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 16)
	private PaymentStatus status;

	@Column(name = "amount", nullable = false, precision = 19, scale = 2)
	private BigDecimal amount;

	@Column(name = "currency", nullable = false, length = 3)
	private String currency;

	@Enumerated(EnumType.STRING)
	@Column(name = "failure_code", length = 24)
	private PaymentFailureCode failureCode;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@Version
	@Column(name = "version", nullable = false)
	private Long version;

	protected PaymentEntity() { }

	PaymentEntity(Payment payment) {
		this.id = payment.id();
		apply(payment);
	}

	void apply(Payment payment) {
		this.referenceType = payment.referenceType();
		this.referenceId = payment.referenceId();
		this.provider = payment.provider();
		this.status = payment.status();
		this.amount = payment.amount();
		this.currency = payment.currency();
		this.failureCode = payment.failureCode();
		this.createdAt = payment.createdAt();
		this.updatedAt = payment.updatedAt();
	}

	UUID id() { return id; }
	PaymentReferenceType referenceType() { return referenceType; }
	UUID referenceId() { return referenceId; }
	PaymentProviderType provider() { return provider; }
	PaymentStatus status() { return status; }
	BigDecimal amount() { return amount; }
	String currency() { return currency; }
	PaymentFailureCode failureCode() { return failureCode; }
	Instant createdAt() { return createdAt; }
	Instant updatedAt() { return updatedAt; }
	long version() { return version == null ? 0 : version; }
}
