package com.spacefit.payment.application;

import com.spacefit.payment.PaymentQueryApi;
import com.spacefit.payment.PaymentAttemptView;
import com.spacefit.payment.PaymentAttemptState;
import com.spacefit.payment.PaymentAttemptMethod;
import com.spacefit.payment.PaymentView;
import com.spacefit.payment.PixInstructionsView;
import com.spacefit.payment.PaymentStatus;
import com.spacefit.payment.application.port.PaymentAdminReadRepository;
import com.spacefit.payment.application.port.PaymentRepository;
import com.spacefit.payment.application.port.PixInstructionStore;
import com.spacefit.payment.domain.payment.Payment;
import com.spacefit.payment.domain.payment.PaymentAttemptStatus;
import com.spacefit.payment.domain.payment.PaymentMethod;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;
import java.time.Clock;

@Service
public class PaymentAdminQueryService implements PaymentQueryApi {
	private final PaymentRepository payments;
	private final PaymentAdminReadRepository adminReads;
	private final PixInstructionStore pixInstructions;
	private final Clock clock;

	public PaymentAdminQueryService(PaymentRepository payments, PaymentAdminReadRepository adminReads,
			PixInstructionStore pixInstructions, Clock clock) {
		this.payments = payments;
		this.adminReads = adminReads;
		this.pixInstructions = pixInstructions;
		this.clock = clock;
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<PaymentView> findById(UUID paymentId) {
		return payments.findById(paymentId).map(PaymentAdminQueryService::view);
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<PaymentAttemptView> findLatestAttempt(UUID paymentId) {
		if (paymentId == null) return Optional.empty();
		return payments.findById(paymentId).flatMap(payment -> payment.attempts().stream()
				.reduce((first, second) -> second)
				.map(attempt -> new PaymentAttemptView(attempt.id(),
						PaymentAttemptMethod.valueOf(attempt.method().name()),
						PaymentAttemptState.valueOf(attempt.status().name()),
						attempt.failureCode() == null ? null : attempt.failureCode().name(),
						attempt.providerExpiresAt(), attempt.updatedAt())));
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<PixInstructionsView> findPixInstructions(UUID paymentId, UUID attemptId) {
		if (paymentId == null || attemptId == null) return Optional.empty();
		Payment payment = payments.findById(paymentId).orElse(null);
		if (payment == null || payment.status() != PaymentStatus.PENDING
				|| payment.attempts().stream().noneMatch(attempt -> attempt.id().equals(attemptId)
						&& attempt.method() == PaymentMethod.PIX
						&& attempt.status() == PaymentAttemptStatus.PENDING_PROVIDER)) {
			return Optional.empty();
		}
		return pixInstructions.findByAttemptId(attemptId)
				.filter(display -> display.paymentId().equals(paymentId))
				.filter(display -> display.expiresAt() == null
						|| display.expiresAt().isAfter(clock.instant()));
	}

	@Transactional(readOnly = true)
	public Optional<PaymentAdminDetail> detail(UUID paymentId) {
		return payments.findById(paymentId).map(payment -> new PaymentAdminDetail(view(payment),
				payment.attempts().stream().map(attempt -> new PaymentAdminDetail.Attempt(
						attempt.id(), attempt.method(), attempt.status(),
						attempt.failureCode() == null ? null : attempt.failureCode().name(),
						attempt.createdAt(), attempt.updatedAt())).toList()));
	}

	@Transactional(readOnly = true)
	public PaymentAdminPage search(PaymentAdminFilter filter, int page, int size) {
		if (page < 0 || size < 1 || size > 100) {
			throw new IllegalArgumentException("Invalid Payment page or size");
		}
		return adminReads.search(filter, page, size);
	}

	private static PaymentView view(Payment payment) {
		return new PaymentView(payment.id(), payment.referenceType(), payment.referenceId(),
				payment.provider(), payment.status(), payment.amount(), payment.currency(),
				payment.failureCode() == null ? null : payment.failureCode().name(),
				payment.createdAt(), payment.updatedAt(), payment.version());
	}
}
