package com.spacefit.payment.application.port;

import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.domain.payment.Payment;

import java.util.Optional;
import java.util.UUID;

/** Aggregate persistence port. A write persists Payment and its attempts atomically. */
public interface PaymentRepository {
	Optional<Payment> findById(UUID id);
	Optional<Payment> findByReference(PaymentReferenceType type, UUID referenceId);
	/** Serializes concurrent creation before the reference has a Payment row. Caller transaction required. */
	void lockReferenceForCreate(PaymentReferenceType type, UUID referenceId);

	/** Must run inside the caller's transaction; locks the root before changing attempts. */
	Optional<Payment> findByIdForUpdate(UUID id);
	Optional<Payment> findByReferenceForUpdate(PaymentReferenceType type, UUID referenceId);

	Payment save(Payment payment);
}
