package com.spacefit.payment.infrastructure.persistence;

import com.spacefit.payment.application.port.PaymentAttemptRepository;
import com.spacefit.payment.domain.payment.PaymentAttempt;
import com.spacefit.payment.domain.payment.PaymentAttemptStatus;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
class PaymentAttemptRepositoryAdapter implements PaymentAttemptRepository {
	private static final EnumSet<PaymentAttemptStatus> ACTIVE = EnumSet.of(
			PaymentAttemptStatus.QUEUED, PaymentAttemptStatus.PROCESSING,
			PaymentAttemptStatus.PENDING_PROVIDER, PaymentAttemptStatus.RETRYABLE_ERROR);

	private final SpringDataPaymentAttemptRepository attempts;

	PaymentAttemptRepositoryAdapter(SpringDataPaymentAttemptRepository attempts) {
		this.attempts = attempts;
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<PaymentAttempt> findById(UUID id) {
		return attempts.findById(id).map(PaymentPersistenceMapper::toDomain);
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<PaymentAttempt> findByClientRequestId(UUID paymentId, UUID clientRequestId) {
		return attempts.findByPaymentIdAndClientRequestId(paymentId, clientRequestId)
				.map(PaymentPersistenceMapper::toDomain);
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<PaymentAttempt> findByExternalOrderId(String externalOrderId) {
		if (externalOrderId == null) return Optional.empty();
		return attempts.findByExternalOrderId(externalOrderId).map(PaymentPersistenceMapper::toDomain);
	}

	@Override
	@Transactional(readOnly = true)
	public List<PaymentAttempt> findByPaymentId(UUID paymentId) {
		return attempts.findAllByPaymentIdOrderByCreatedAtAscIdAsc(paymentId).stream()
				.map(PaymentPersistenceMapper::toDomain).toList();
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<PaymentAttempt> findActiveByPaymentId(UUID paymentId) {
		return attempts.findActiveByPaymentId(paymentId, ACTIVE).map(PaymentPersistenceMapper::toDomain);
	}

	@Override
	@Transactional(propagation = Propagation.MANDATORY)
	public Optional<PaymentAttempt> findByIdForUpdate(UUID id) {
		return attempts.findByIdForUpdate(id).map(PaymentPersistenceMapper::toDomain);
	}
}
