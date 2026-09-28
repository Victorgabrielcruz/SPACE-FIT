package com.spacefit.payment.infrastructure.config;

import com.spacefit.messaging.MessagingProperties;
import com.spacefit.payment.application.ProcessQueuedPaymentAttempt;
import com.spacefit.payment.application.ReconcileMercadoPagoOrderWebhooks;
import com.spacefit.payment.application.RecoverMercadoPagoAttempts;
import com.spacefit.payment.api.webhook.MercadoPagoOrderWebhookController;
import com.spacefit.payment.infrastructure.messaging.PaymentAttemptRequestedHandler;
import com.spacefit.payment.infrastructure.persistence.AttemptInstructionCipher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.type.AnnotatedTypeMetadata;

/** Explicit admission gate for new Order payments; existing attempts never depend on this bean. */
@Configuration(proxyBeanMethods = false)
class MercadoPagoCheckoutConfiguration {
	private static final String ENABLED = "spacefit.payment.mercado-pago.checkout-enabled";

	@Bean
	@Conditional(CheckoutEnabled.class)
	MercadoPagoCheckoutAvailability mercadoPagoCheckoutAvailability(MercadoPagoProperties settings,
			AttemptInstructionCipher cipher, MessagingProperties messaging,
			PaymentAttemptRequestedHandler handler, ProcessQueuedPaymentAttempt processor,
			RecoverMercadoPagoAttempts recovery, ReconcileMercadoPagoOrderWebhooks reconciliation,
			MercadoPagoOrderWebhookController webhook) {
		settings.validate();
		if (!settings.isComplete()) {
			throw new IllegalStateException("Mercado Pago checkout requires complete configuration: "
					+ settings.missingFields());
		}
		if (!cipher.isConfigured()) {
			throw new IllegalStateException("Mercado Pago checkout requires payment instruction encryption");
		}
		messaging.validate();
		if (messaging.getTransport() == MessagingProperties.Transport.AWS
				&& messaging.getAws().getQueueUrls().stream()
						.noneMatch(url -> url.endsWith("-spacefit-payment-processing-v1"))) {
			throw new IllegalStateException("Mercado Pago checkout requires the Payment processing queue");
		}
		return new MercadoPagoCheckoutAvailability() { };
	}

	static final class CheckoutEnabled implements Condition {
		@Override
		public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
			String configured = context.getEnvironment().getProperty(ENABLED, "false");
			if ("true".equalsIgnoreCase(configured)) return true;
			if ("false".equalsIgnoreCase(configured)) return false;
			throw new IllegalStateException("Mercado Pago checkout-enabled must be true or false");
		}
	}
}
