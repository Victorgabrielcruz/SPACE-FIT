package com.spacefit.payment.infrastructure.persistence;

import com.spacefit.payment.domain.payment.Payment;
import com.spacefit.payment.domain.payment.PaymentAttempt;

import java.util.List;

final class PaymentPersistenceMapper {
	private PaymentPersistenceMapper() { }

	static Payment toDomain(PaymentEntity entity, List<PaymentAttemptEntity> attempts) {
		return Payment.restore(entity.id(), entity.referenceType(), entity.referenceId(),
				entity.provider(), entity.status(), entity.amount(), entity.currency(),
				entity.failureCode(), entity.createdAt(), entity.updatedAt(), entity.version(),
				attempts.stream().map(PaymentPersistenceMapper::toDomain).toList());
	}

	static PaymentAttempt toDomain(PaymentAttemptEntity entity) {
		return PaymentAttempt.restore(entity.id(), entity.paymentId(), entity.clientRequestId(),
				entity.method(), entity.status(), entity.externalOrderId(), entity.externalPaymentId(),
				entity.failureCode(), entity.providerExpiresAt(), entity.createdAt(),
				entity.updatedAt(), entity.version());
	}
}
