package com.spacefit.payment.infrastructure.persistence;

import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.domain.payment.PaymentAttemptStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface SpringDataPaymentRepository extends JpaRepository<PaymentEntity, UUID> {
	Optional<PaymentEntity> findByReferenceTypeAndReferenceId(PaymentReferenceType type, UUID referenceId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select p from PaymentEntity p where p.id = :id")
	Optional<PaymentEntity> findByIdForUpdate(@Param("id") UUID id);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select p from PaymentEntity p where p.referenceType = :type and p.referenceId = :referenceId")
	Optional<PaymentEntity> findByReferenceForUpdate(@Param("type") PaymentReferenceType type,
			@Param("referenceId") UUID referenceId);
}

interface SpringDataPaymentAttemptRepository extends JpaRepository<PaymentAttemptEntity, UUID> {
	Optional<PaymentAttemptEntity> findByPaymentIdAndClientRequestId(UUID paymentId, UUID clientRequestId);
	Optional<PaymentAttemptEntity> findByExternalOrderId(String externalOrderId);
	List<PaymentAttemptEntity> findAllByPaymentIdOrderByCreatedAtAscIdAsc(UUID paymentId);

	@Query("select a from PaymentAttemptEntity a where a.paymentId = :paymentId and a.status in :statuses")
	Optional<PaymentAttemptEntity> findActiveByPaymentId(@Param("paymentId") UUID paymentId,
			@Param("statuses") Collection<PaymentAttemptStatus> statuses);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select a from PaymentAttemptEntity a where a.id = :id")
	Optional<PaymentAttemptEntity> findByIdForUpdate(@Param("id") UUID id);
}
