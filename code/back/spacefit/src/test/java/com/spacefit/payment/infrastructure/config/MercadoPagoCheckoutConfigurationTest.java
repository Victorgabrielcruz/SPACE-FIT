package com.spacefit.payment.infrastructure.config;

import com.spacefit.messaging.MessagingProperties;
import com.spacefit.payment.PaymentProviderType;
import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.CreatePendingPaymentCommand;
import com.spacefit.payment.application.PaymentApplicationService;
import com.spacefit.payment.application.port.AttemptInstructionStore;
import com.spacefit.payment.application.port.PaymentEventPublisher;
import com.spacefit.payment.application.port.PaymentProvider;
import com.spacefit.payment.application.port.PaymentRepository;
import com.spacefit.payment.domain.payment.Payment;
import com.spacefit.messaging.BusinessMessagePublisher;
import com.spacefit.payment.application.ProcessQueuedPaymentAttempt;
import com.spacefit.payment.application.ReconcileMercadoPagoOrderWebhooks;
import com.spacefit.payment.application.RecoverMercadoPagoAttempts;
import com.spacefit.payment.infrastructure.messaging.PaymentAttemptRequestedHandler;
import com.spacefit.payment.api.webhook.MercadoPagoOrderWebhookController;
import com.spacefit.payment.infrastructure.persistence.AttemptInstructionCipher;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.ArgumentMatchers.any;

class MercadoPagoCheckoutConfigurationTest {
	private final PaymentInfrastructureConfiguration paymentConfiguration = new PaymentInfrastructureConfiguration();

	@Test
	void completeSettingsAloneNeverEnableNewOrderPayments() {
		runner(complete(), new AttemptInstructionCipher("test", testKey()), local())
				.run(context -> {
					assertNull(context.getStartupFailure());
					assertFalse(context.containsBean("mercadoPagoCheckoutAvailability"));
					assertEquals(PaymentProviderType.FAKE, paymentConfiguration.paymentProviderResolver(
							context.getBean(MercadoPagoProperties.class),
							context.getBeanProvider(MercadoPagoCheckoutAvailability.class))
							.resolve(PaymentReferenceType.ORDER));
				});
	}

	@Test
	void explicitGateWithLocalProcessingSelectsOnlyNewOrderPayments() {
		runner(complete(), new AttemptInstructionCipher("test", testKey()), local())
				.withPropertyValues("spacefit.payment.mercado-pago.checkout-enabled=true")
				.run(context -> {
					assertNull(context.getStartupFailure());
					var resolver = paymentConfiguration.paymentProviderResolver(
							context.getBean(MercadoPagoProperties.class),
							context.getBeanProvider(MercadoPagoCheckoutAvailability.class));
					assertEquals(PaymentProviderType.MERCADO_PAGO, resolver.resolve(PaymentReferenceType.ORDER));
					assertEquals(PaymentProviderType.FAKE, resolver.resolve(PaymentReferenceType.COUNTER_SALE));
					assertEquals(PaymentProviderType.MERCADO_PAGO, resolver.resolve(PaymentReferenceType.ORDER));
				});
	}

	@Test
	void applicationServicePersistsTheSelectedProviderOnNewOrderPayment() {
		runner(complete(), new AttemptInstructionCipher("test", testKey()), local())
				.withPropertyValues("spacefit.payment.mercado-pago.checkout-enabled=true")
				.run(context -> {
					assertNull(context.getStartupFailure());
					PaymentRepository payments = mock(PaymentRepository.class);
					UUID referenceId = UUID.randomUUID();
					UUID paymentId = UUID.randomUUID();
					when(payments.findByReference(PaymentReferenceType.ORDER, referenceId)).thenReturn(Optional.empty());
					when(payments.save(any(Payment.class))).thenAnswer(call -> call.getArgument(0));
					var resolver = paymentConfiguration.paymentProviderResolver(
							context.getBean(MercadoPagoProperties.class),
							context.getBeanProvider(MercadoPagoCheckoutAvailability.class));
					var service = new PaymentApplicationService(payments, resolver, () -> paymentId,
							mock(PaymentEventPublisher.class), mock(PaymentProvider.class),
							mock(AttemptInstructionStore.class), mock(BusinessMessagePublisher.class), Clock.systemUTC());
					var view = service.createPending(new CreatePendingPaymentCommand(PaymentReferenceType.ORDER,
							referenceId, new BigDecimal("25.00"), UUID.randomUUID()));
					assertEquals(PaymentProviderType.MERCADO_PAGO, view.provider());
					verify(payments).save(any(Payment.class));
				});
	}

	@Test
	void disablingAdmissionPreservesTheProviderOfAnExistingPayment() {
		runner(complete(), new AttemptInstructionCipher("test", testKey()), local())
				.withPropertyValues("spacefit.payment.mercado-pago.checkout-enabled=false")
				.run(context -> {
					assertNull(context.getStartupFailure());
					UUID referenceId = UUID.randomUUID();
					Payment existing = Payment.create(UUID.randomUUID(), PaymentReferenceType.ORDER,
							referenceId, PaymentProviderType.MERCADO_PAGO, new BigDecimal("25.00"), Instant.now());
					PaymentRepository payments = mock(PaymentRepository.class);
					when(payments.findByReference(PaymentReferenceType.ORDER, referenceId))
							.thenReturn(Optional.of(existing));
					var resolver = paymentConfiguration.paymentProviderResolver(
							context.getBean(MercadoPagoProperties.class),
							context.getBeanProvider(MercadoPagoCheckoutAvailability.class));
					var service = new PaymentApplicationService(payments, resolver, UUID::randomUUID,
							mock(PaymentEventPublisher.class), mock(PaymentProvider.class),
							mock(AttemptInstructionStore.class), mock(BusinessMessagePublisher.class), Clock.systemUTC());
					assertEquals(PaymentProviderType.MERCADO_PAGO,
							service.createPending(new CreatePendingPaymentCommand(PaymentReferenceType.ORDER,
									referenceId, new BigDecimal("25.00"), UUID.randomUUID())).provider());
				});
	}

	@Test
	void enabledGateFailsStartupForIncompleteConfiguration() {
		MercadoPagoProperties incomplete = complete();
		incomplete.setWebhookSecret(null);
		runner(incomplete, new AttemptInstructionCipher("test", testKey()), local())
				.withPropertyValues("spacefit.payment.mercado-pago.checkout-enabled=true")
				.run(context -> assertEquals(
					"Mercado Pago checkout requires complete configuration: [webhook-secret]",
					rootCause(context.getStartupFailure()).getMessage()));
	}

	@Test
	void enabledGateFailsStartupWhenInstructionEncryptionIsUnavailable() {
		runner(complete(), new AttemptInstructionCipher(null, null), local())
				.withPropertyValues("spacefit.payment.mercado-pago.checkout-enabled=true")
				.run(context -> assertEquals("Mercado Pago checkout requires payment instruction encryption",
					rootCause(context.getStartupFailure()).getMessage()));
	}

	@Test
	void enabledAwsGateRequiresPaymentQueue() {
		MessagingProperties messaging = new MessagingProperties();
		messaging.setTransport(MessagingProperties.Transport.AWS);
		messaging.getAws().setRegion("sa-east-1");
		messaging.getAws().setTopicArn("arn:aws:sns:sa-east-1:000000000000:test");
		messaging.getAws().setQueueUrls(List.of("https://sqs.sa-east-1.amazonaws.com/000000000000/test-other-queue"));
		runner(complete(), new AttemptInstructionCipher("test", testKey()), messaging)
				.withPropertyValues("spacefit.payment.mercado-pago.checkout-enabled=true")
				.run(context -> assertEquals("Mercado Pago checkout requires the Payment processing queue",
					rootCause(context.getStartupFailure()).getMessage()));
	}

	@Test
	void enabledAwsGateAcceptsTheConfiguredPaymentQueue() {
		MessagingProperties messaging = new MessagingProperties();
		messaging.setTransport(MessagingProperties.Transport.AWS);
		messaging.getAws().setRegion("sa-east-1");
		messaging.getAws().setTopicArn("arn:aws:sns:sa-east-1:000000000000:test");
		messaging.getAws().setQueueUrls(List.of(
				"https://sqs.sa-east-1.amazonaws.com/000000000000/test-spacefit-payment-processing-v1"));
		runner(complete(), new AttemptInstructionCipher("test", testKey()), messaging)
				.withPropertyValues("spacefit.payment.mercado-pago.checkout-enabled=true")
				.run(context -> {
					assertNull(context.getStartupFailure());
					assertNotNull(context.getBean(MercadoPagoCheckoutAvailability.class));
				});
	}

	@Test
	void mistypedActivationFailsInsteadOfSilentlySelectingFake() {
		runner(complete(), new AttemptInstructionCipher("test", testKey()), local())
				.withPropertyValues("spacefit.payment.mercado-pago.checkout-enabled=tru")
				.run(context -> assertEquals("Mercado Pago checkout-enabled must be true or false",
					rootCause(context.getStartupFailure()).getMessage()));
	}

	private static ApplicationContextRunner runner(MercadoPagoProperties settings,
			AttemptInstructionCipher cipher, MessagingProperties messaging) {
		return new ApplicationContextRunner()
				.withUserConfiguration(MercadoPagoCheckoutConfiguration.class)
				.withBean(MercadoPagoProperties.class, () -> settings)
				.withBean(AttemptInstructionCipher.class, () -> cipher)
				.withBean(MessagingProperties.class, () -> messaging)
				.withBean(PaymentAttemptRequestedHandler.class, () -> mock(PaymentAttemptRequestedHandler.class))
				.withBean(ProcessQueuedPaymentAttempt.class, () -> mock(ProcessQueuedPaymentAttempt.class))
				.withBean(RecoverMercadoPagoAttempts.class, () -> mock(RecoverMercadoPagoAttempts.class))
				.withBean(ReconcileMercadoPagoOrderWebhooks.class,
						() -> mock(ReconcileMercadoPagoOrderWebhooks.class))
				.withBean(MercadoPagoOrderWebhookController.class,
						() -> mock(MercadoPagoOrderWebhookController.class));
	}

	private static MessagingProperties local() {
		return new MessagingProperties();
	}

	private static MercadoPagoProperties complete() {
		MercadoPagoProperties settings = new MercadoPagoProperties();
		settings.setAccessToken("test-token");
		settings.setPublicKey("test-public-key");
		settings.setWebhookSecret("test-webhook-secret");
		settings.setNotificationUrl("https://payments.example.test/api/v1/payments/webhooks/mercado-pago");
		return settings;
	}

	private static String testKey() {
		return Base64.getEncoder().encodeToString(new byte[32]);
	}

	private static Throwable rootCause(Throwable failure) {
		assertNotNull(failure);
		while (failure.getCause() != null) failure = failure.getCause();
		return failure;
	}
}
