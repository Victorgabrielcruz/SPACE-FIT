package com.spacefit.payment.application.port;

import com.spacefit.payment.domain.payment.PaymentAttempt;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Attempt lookups; updates go through PaymentRepository after locking the Payment root. */
public interface PaymentAttemptRepository {
	Optional<PaymentAttempt> findById(UUID id);
	Optional<PaymentAttempt> findByClientRequestId(UUID paymentId, UUID clientRequestId);
	Optional<PaymentAttempt> findByExternalOrderId(String externalOrderId);
	List<PaymentAttempt> findByPaymentId(UUID paymentId);
	Optional<PaymentAttempt> findActiveByPaymentId(UUID paymentId);

	/** Must run inside the caller's transaction, after locking the Payment root. */
	Optional<PaymentAttempt> findByIdForUpdate(UUID id);
}
