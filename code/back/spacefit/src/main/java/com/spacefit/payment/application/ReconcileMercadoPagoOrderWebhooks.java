package com.spacefit.payment.application;

import com.spacefit.payment.application.port.OrderWebhookInbox;
import com.spacefit.payment.infrastructure.config.MercadoPagoProperties;
import com.spacefit.payment.infrastructure.provider.mercadopago.MercadoPagoOrderLookupClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** Short scheduled batches keep the webhook acknowledgement independent from the provider GET. */
@Component
public class ReconcileMercadoPagoOrderWebhooks {
	private static final Logger LOG = LoggerFactory.getLogger(ReconcileMercadoPagoOrderWebhooks.class);
	private final OrderWebhookInbox inbox;
	private final MercadoPagoOrderLookupClient orders;
	private final PaymentResultApplicationService results;
	private final MercadoPagoProperties settings;

	public ReconcileMercadoPagoOrderWebhooks(OrderWebhookInbox inbox, MercadoPagoOrderLookupClient orders,
			PaymentResultApplicationService results, MercadoPagoProperties settings) {
		this.inbox = inbox;
		this.orders = orders;
		this.results = results;
		this.settings = settings;
	}

	@Scheduled(fixedDelayString = "${spacefit.payment.webhook-reconcile-interval-ms:10000}")
	public void processPending() {
		if (settings.getAccessToken() == null || settings.getAccessToken().isBlank()) return;
		for (OrderWebhookInbox.Claim claim : inbox.claim(10)) {
			try {
				var order = orders.get(claim.externalOrderId());
				UUID correlationId = UUID.nameUUIDFromBytes(
						("mercado-pago-webhook:" + claim.requestId()).getBytes(StandardCharsets.UTF_8));
				if (results.reconcileOrder(order, correlationId)) inbox.complete(claim);
				else inbox.retry(claim, delay(claim.attempts()));
			} catch (RuntimeException exception) {
				LOG.warn("Mercado Pago order reconciliation deferred for request {} ({})",
						claim.requestId(), exception.getClass().getSimpleName());
				inbox.retry(claim, delay(claim.attempts()));
			}
		}
	}

	private static int delay(int attempts) {
		return (int) Math.min(900, 5L << Math.min(Math.max(attempts, 1), 7));
	}
}
