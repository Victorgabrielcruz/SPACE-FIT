package com.spacefit.payment.infrastructure.persistence;

import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.application.port.PaymentRepository;
import com.spacefit.payment.domain.payment.Payment;
import com.spacefit.payment.domain.payment.PaymentAttempt;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** JPA adapter. The Payment row is the serialization point for all attempt writes. */
@Repository
class PaymentRepositoryAdapter implements PaymentRepository {
	private final SpringDataPaymentRepository payments;
	private final SpringDataPaymentAttemptRepository attempts;
	private final EntityManager entityManager;

	PaymentRepositoryAdapter(SpringDataPaymentRepository payments,
			SpringDataPaymentAttemptRepository attempts, EntityManager entityManager) {
		this.payments = payments;
		this.attempts = attempts;
		this.entityManager = entityManager;
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<Payment> findById(UUID id) {
		return payments.findById(id).map(this::withAttempts);
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<Payment> findByReference(PaymentReferenceType type, UUID referenceId) {
		return payments.findByReferenceTypeAndReferenceId(type, referenceId).map(this::withAttempts);
	}

	@Override
	@Transactional(propagation = Propagation.MANDATORY)
	public void lockReferenceForCreate(PaymentReferenceType type, UUID referenceId) {
		Objects.requireNonNull(type, "Payment reference type is required");
		Objects.requireNonNull(referenceId, "Payment reference id is required");
		long key = 0x5041594d454e5400L ^ ((long) type.ordinal() << 56)
				^ referenceId.getMostSignificantBits()
				^ Long.rotateLeft(referenceId.getLeastSignificantBits(), 1);
		entityManager.createNativeQuery("select pg_advisory_xact_lock(:key)")
				.setParameter("key", key).getSingleResult();
	}

	@Override
	@Transactional(propagation = Propagation.MANDATORY)
	public Optional<Payment> findByIdForUpdate(UUID id) {
		return payments.findByIdForUpdate(id).map(this::withAttempts);
	}

	@Override
	@Transactional(propagation = Propagation.MANDATORY)
	public Optional<Payment> findByReferenceForUpdate(PaymentReferenceType type, UUID referenceId) {
		return payments.findByReferenceForUpdate(type, referenceId).map(this::withAttempts);
	}

	@Override
	@Transactional
	public Payment save(Payment payment) {
		PaymentEntity entity = payments.findByIdForUpdate(payment.id()).orElse(null);
		boolean existingRoot = entity != null;
		boolean rootChanged = false;
		if (entity == null) {
			if (payment.version() != 0) throw stale(payment.id());
			entity = payments.saveAndFlush(new PaymentEntity(payment));
		} else {
			if (entity.version() != payment.version() || !sameIdentity(entity, payment)) {
				throw stale(payment.id());
			}
			rootChanged = entity.status() != payment.status()
					|| entity.failureCode() != payment.failureCode()
					|| !entity.updatedAt().equals(payment.updatedAt());
			entity.apply(payment);
		}

		List<PaymentAttemptEntity> stored = attempts.findAllByPaymentIdOrderByCreatedAtAscIdAsc(payment.id());
		Set<UUID> incomingIds = new HashSet<>();
		for (PaymentAttempt attempt : payment.attempts()) incomingIds.add(attempt.id());
		if (stored.stream().anyMatch(a -> !incomingIds.contains(a.id()))) throw stale(payment.id());

		boolean attemptChanged = false;
		List<PaymentAttempt> newAttempts = new ArrayList<>();
		for (PaymentAttempt attempt : payment.attempts()) {
			PaymentAttemptEntity existing = attempts.findById(attempt.id()).orElse(null);
			if (existing == null) {
				newAttempts.add(attempt);
				attemptChanged = true;
			} else {
				if (!sameAttemptIdentity(existing, attempt) || existing.version() > attempt.version()
						|| existing.version() == attempt.version() && !sameAttemptState(existing, attempt)) {
					throw stale(payment.id());
				}
				if (existing.version() < attempt.version()) {
					existing.apply(attempt);
					attemptChanged = true;
				}
			}
		}
		// Retire a tentativa ativa antiga antes do INSERT da nova: Hibernate pode ordenar INSERTs antes de UPDATEs.
		attempts.flush();
		for (PaymentAttempt attempt : newAttempts) attempts.save(new PaymentAttemptEntity(attempt));
		attempts.flush();
		if (attemptChanged && !rootChanged && existingRoot) {
			entityManager.lock(entity, LockModeType.PESSIMISTIC_FORCE_INCREMENT);
		}
		entityManager.flush();
		return withAttempts(entity);
	}

	private Payment withAttempts(PaymentEntity entity) {
		return PaymentPersistenceMapper.toDomain(entity,
				attempts.findAllByPaymentIdOrderByCreatedAtAscIdAsc(entity.id()));
	}

	private static boolean sameIdentity(PaymentEntity entity, Payment payment) {
		return entity.referenceType() == payment.referenceType()
				&& entity.referenceId().equals(payment.referenceId())
				&& entity.provider() == payment.provider()
				&& entity.amount().compareTo(payment.amount()) == 0
				&& entity.currency().equals(payment.currency())
				&& entity.createdAt().equals(payment.createdAt());
	}

	private static boolean sameAttemptIdentity(PaymentAttemptEntity entity, PaymentAttempt attempt) {
		return entity.paymentId().equals(attempt.paymentId())
				&& entity.clientRequestId().equals(attempt.clientRequestId())
				&& entity.method() == attempt.method()
				&& entity.createdAt().equals(attempt.createdAt());
	}

	private static boolean sameAttemptState(PaymentAttemptEntity entity, PaymentAttempt attempt) {
		return entity.status() == attempt.status()
				&& Objects.equals(entity.externalOrderId(), attempt.externalOrderId())
				&& Objects.equals(entity.externalPaymentId(), attempt.externalPaymentId())
				&& entity.failureCode() == attempt.failureCode()
				&& Objects.equals(entity.providerExpiresAt(), attempt.providerExpiresAt())
				&& entity.updatedAt().equals(attempt.updatedAt());
	}

	private static OptimisticLockingFailureException stale(UUID id) {
		return new OptimisticLockingFailureException("Payment aggregate was concurrently modified: " + id);
	}
}
