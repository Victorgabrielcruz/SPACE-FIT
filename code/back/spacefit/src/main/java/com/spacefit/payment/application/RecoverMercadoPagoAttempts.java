package com.spacefit.payment.application;

import com.spacefit.payment.PaymentAttemptRequestedPayload;
import com.spacefit.payment.PaymentProviderType;
import com.spacefit.payment.application.port.PaymentAttemptRecoveryQueue;
import com.spacefit.payment.domain.payment.PaymentAttemptStatus;
import com.spacefit.payment.infrastructure.config.MercadoPagoProperties;
import com.spacefit.payment.infrastructure.provider.mercadopago.MercadoPagoOrderLookupClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** Recovers stale attempts even when the original SQS message is lost or in the DLQ. */
@Component
public class RecoverMercadoPagoAttempts {
	private static final Logger LOG = LoggerFactory.getLogger(RecoverMercadoPagoAttempts.class);
	private final PaymentAttemptRecoveryQueue queue;
	private final MercadoPagoOrderLookupClient orders;
	private final PaymentResultApplicationService results;
	private final ProcessQueuedPaymentAttempt processor;
	private final MercadoPagoProperties settings;

	public RecoverMercadoPagoAttempts(PaymentAttemptRecoveryQueue queue,
			MercadoPagoOrderLookupClient orders, PaymentResultApplicationService results,
			ProcessQueuedPaymentAttempt processor, MercadoPagoProperties settings) {
		this.queue = queue;
		this.orders = orders;
		this.results = results;
		this.processor = processor;
		this.settings = settings;
	}

	@Scheduled(fixedDelayString = "${spacefit.payment.attempt-recovery-interval-ms:60000}")
	public void processPending() {
		if (settings.getAccessToken() == null || settings.getAccessToken().isBlank()) return;
		for (PaymentAttemptRecoveryQueue.Claim claim : queue.claim(10)) {
			int delaySeconds = delay(claim.recoveryAttempts());
			try {
				UUID correlationId = UUID.nameUUIDFromBytes(
						("mercado-pago-recovery:" + claim.attemptId()).getBytes(StandardCharsets.UTF_8));
				if (claim.status() == PaymentAttemptStatus.QUEUED) {
					// The root lock lets only one worker initiate the first POST.
					processor.process(new PaymentAttemptRequestedPayload(claim.attemptId(), claim.paymentId(),
							PaymentProviderType.MERCADO_PAGO, claim.method(), claim.createdAt()), correlationId);
				} else {
					var order = claim.externalOrderId() == null
							? orders.findByAttempt(claim.attemptId(), claim.createdAt())
							: java.util.Optional.of(orders.get(claim.externalOrderId()));
					if (order.isPresent() && !results.reconcileOrder(order.get(), correlationId)) {
						LOG.warn("Mercado Pago attempt {} requires reconciliation review", claim.attemptId());
					}
				}
			} catch (RuntimeException exception) {
				LOG.warn("Mercado Pago attempt {} recovery deferred ({})", claim.attemptId(),
						exception.getClass().getSimpleName());
			} finally {
				queue.reschedule(claim, delaySeconds);
			}
		}
	}

	private static int delay(int attempts) {
		return (int) Math.min(3600, 30L << Math.min(Math.max(attempts, 1), 7));
	}
}
